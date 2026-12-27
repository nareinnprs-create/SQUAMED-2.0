'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';
import {
  Badge,
  Button,
  ContentPanel,
  PageHeader,
  Stack,
  StatusIndicator,
  Toggle,
} from '@squamed/ui';
import { Can } from '@/components/can';
import type { ApiFetch } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import {
  defaultWorklist,
  filterWorklistItems,
  visibleWorklists,
  worklistConfig,
  type WorklistItem,
  type WorklistSummary,
} from '@/lib/worklists';
import { useBarcodeScanner } from '@/lib/worklists-barcode';
import { useHotkeys } from '@/lib/worklists-hotkeys';
import {
  readSummaryCache,
  readWorklistCache,
  useLowBandwidthMode,
  useOnlineStatus,
  writeSummaryCache,
  writeWorklistCache,
} from '@/lib/worklists-offline';
import { printWorklistSheet } from '@/lib/worklists-print';
import { AdmissionRequestForm } from './admission-request-form';
import { BillingPaymentForm } from './billing-payment-form';
import { InsurancePolicyForm } from './insurance-policy-form';
import { QueueDisplay } from './queue-display';
import { QuickVisitForm } from './quick-visit-form';
import { ScanField } from './scan-field';
import { WardTransferForm } from './ward-transfer-form';
import { WorklistTable } from './worklist-table';

const TAB_STYLE =
  '.sq-wl-tabs{display:flex;gap:8px;flex-wrap:wrap;}' +
  '.sq-wl-tab{display:inline-flex;align-items:center;gap:6px;min-height:36px;padding:0 12px;border-radius:999px;border:1px solid var(--sq-border);background:var(--sq-surface);color:var(--sq-fg);font-size:13px;cursor:pointer;font-family:inherit;}' +
  '.sq-wl-tab[aria-selected="true"]{background:var(--sq-primary);color:var(--sq-primary-fg);border-color:var(--sq-primary);font-weight:600;}' +
  '.sq-wl-tab kbd{font-size:10px;opacity:.7;border:1px solid currentColor;border-radius:3px;padding:0 4px;}' +
  '@media (max-width: 640px){.sq-wl-tab{min-height:42px;}.sq-wl-toolbar{gap:10px !important;}}';

interface SummaryMapEntry {
  count: number;
  label: string;
}

function summaryMap(summary: WorklistSummary | null): Record<string, SummaryMapEntry> {
  const out: Record<string, SummaryMapEntry> = {};
  for (const item of summary?.worklists ?? []) {
    out[item.kind] = { count: item.count, label: item.label };
  }
  return out;
}

export function WorklistsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const roles = auth?.user?.roles ?? [];
  const online = useOnlineStatus();
  const [lowBandwidth, setLowBandwidth] = useLowBandwidthMode();
  const tabs = useMemo(() => visibleWorklists(permissions, roles), [permissions, roles]);

  const [tab, setTab] = useState('');
  const [items, setItems] = useState<WorklistItem[]>([]);
  const [summary, setSummary] = useState<WorklistSummary | null>(null);
  const [cachedAt, setCachedAt] = useState<string | null>(null);
  const [summaryCachedAt, setSummaryCachedAt] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [query, setQuery] = useState('');
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [helpOpen, setHelpOpen] = useState(false);
  const searchInputRef = useRef<HTMLInputElement | null>(null);
  const scanInputRef = useRef<HTMLInputElement | null>(null);

  const activeConfig = worklistConfig(tab) ?? tabs[0];
  const counts = useMemo(() => summaryMap(summary), [summary]);
  const filtered = useMemo(() => filterWorklistItems(items, query), [items, query]);
  const selectedItem = useMemo(() => items.find((item) => item.id === selectedId) ?? null, [items, selectedId]);

  // Pick the URL-requested tab when permitted, otherwise the seat's role-first worklist.
  useEffect(() => {
    if (tab && tabs.some((entry) => entry.kind === tab)) return;
    const requested = typeof window !== 'undefined' ? new URLSearchParams(window.location.search).get('tab') : null;
    const next =
      requested && tabs.some((entry) => entry.kind === requested)
        ? requested
        : defaultWorklist(permissions, roles);
    setTab(tabs.some((entry) => entry.kind === next) ? next : (tabs[0]?.kind ?? ''));
  }, [tab, tabs, permissions, roles]);

  const loadSummary = useCallback(async () => {
    try {
      const data = await apiFetch<WorklistSummary>('/worklists/summary');
      if (data && Array.isArray(data.worklists)) {
        setSummary(data);
        setSummaryCachedAt(null);
        writeSummaryCache(data);
      }
    } catch {
      const cached = readSummaryCache();
      if (cached) {
        setSummary(cached.summary);
        setSummaryCachedAt(cached.cachedAt);
      }
    }
  }, [apiFetch]);

  const loadItems = useCallback(
    async (quiet = false) => {
      if (!activeConfig) return;
      if (!quiet) setLoading(true);
      setError(null);
      try {
        const data = await apiFetch<WorklistItem[]>(activeConfig.endpoint);
        const rows = Array.isArray(data) ? data : [];
        setItems(rows);
        setCachedAt(null);
        writeWorklistCache(activeConfig.kind, rows);
      } catch (e) {
        const cached = readWorklistCache(activeConfig.kind);
        if (cached) {
          setItems(cached.items);
          setCachedAt(cached.cachedAt);
          setError(null);
        } else {
          setItems([]);
          setError(e instanceof Error ? e.message : 'Failed to load the worklist');
        }
      } finally {
        if (!quiet) setLoading(false);
      }
    },
    [activeConfig, apiFetch],
  );

  useEffect(() => {
    setQuery('');
    setSelectedId(null);
    void loadItems();
  }, [activeConfig, loadItems]);

  useEffect(() => {
    void loadSummary();
  }, [loadSummary]);

  // Polling: slower in low-bandwidth mode, paused offline (cached rows stay readable).
  useEffect(() => {
    if (!online || !activeConfig) return;
    const intervalMs = lowBandwidth ? 60000 : 20000;
    const timer = setInterval(() => void loadItems(true), intervalMs);
    return () => clearInterval(timer);
  }, [online, lowBandwidth, activeConfig, loadItems]);

  useRealtimeRefresh(
    ['queue', 'visit', 'encounter', 'invoice', 'billing', 'admission', 'surgery', 'pharmacy', 'insurance', 'lab', 'radiology', 'him'],
    () => {
      if (online && !lowBandwidth) {
        void loadItems(true);
        void loadSummary();
      }
    },
    500,
  );

  const handleScan = useCallback(
    (code: string) => {
      const needle = code.trim().toLowerCase();
      const exact = items.find((item) =>
        [item.mrn, item.reference, item.token, item.patientName, item.title]
          .filter(Boolean)
          .some((value) => String(value).trim().toLowerCase() === needle),
      );
      setQuery(code);
      if (exact) setSelectedId(exact.id);
    },
    [items],
  );

  useBarcodeScanner({ onScan: handleScan, enabled: online && Boolean(activeConfig) });

  useHotkeys(
    [
      ...tabs.slice(0, 9).map((entry, index) => ({
        key: String(index + 1),
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          setTab(entry.kind);
        },
      })),
      {
        key: 'r',
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          void loadItems();
          void loadSummary();
        },
      },
      {
        key: 'f',
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          searchInputRef.current?.focus();
        },
      },
      {
        key: '/',
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          searchInputRef.current?.focus();
        },
      },
      {
        key: 'b',
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          scanInputRef.current?.focus();
        },
      },
      {
        key: 'p',
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          if (activeConfig) printWorklistSheet(activeConfig.label, filtered);
        },
      },
      {
        key: '?',
        shift: true,
        allowInInput: true,
        handler: (event: KeyboardEvent) => {
          event.preventDefault();
          setHelpOpen((open) => !open);
        },
      },
      {
        key: 'Escape',
        allowInInput: true,
        handler: () => setHelpOpen(false),
      },
    ],
    true,
  );

  if (tabs.length === 0 || !activeConfig) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Worklists" description="Role-specific task lists." />
        <ContentPanel>
          <StatusIndicator tone="warning" label="No worklists are included in your role." />
        </ContentPanel>
      </div>
    );
  }

  const cachedLabel = cachedAt ? new Date(cachedAt).toLocaleTimeString('en-IN') : null;

  return (
    <div style={{ padding: 24, maxWidth: 1400, margin: '0 auto' }}>
      <style>{TAB_STYLE}</style>
      <PageHeader
        title="Worklists"
        description={activeConfig.description}
        actions={
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
            <Toggle checked={lowBandwidth} onCheckedChange={setLowBandwidth} label="Low bandwidth" size="sm" />
            <Button size="sm" variant="outline" onClick={() => printWorklistSheet(activeConfig.label, filtered)}>
              Print
            </Button>
            <Button size="sm" variant="outline" loading={loading} onClick={() => void loadItems()}>
              Refresh
            </Button>
            <Button size="sm" variant="ghost" onClick={() => setHelpOpen((open) => !open)}>
              Shortcuts ?
            </Button>
          </div>
        }
      />

      <Stack gap={16}>
        {!online ? (
          <StatusIndicator
            tone="warning"
            label={
              cachedLabel
                ? `Offline: showing cached rows from ${cachedLabel}. New writes need a connection.`
                : 'Offline: waiting for a connection to load this worklist.'
            }
          />
        ) : null}
        {online && cachedLabel ? (
          <StatusIndicator tone="warning" label={`Network slow or API unavailable: showing cached rows from ${cachedLabel}.`} />
        ) : null}
        {online && lowBandwidth ? (
          <StatusIndicator tone="information" label="Low-bandwidth mode: live refresh paused, polling every 60 seconds." />
        ) : null}
        {summaryCachedAt ? (
          <StatusIndicator tone="neutral" label={`Counts cached from ${new Date(summaryCachedAt).toLocaleTimeString('en-IN')}.`} />
        ) : null}

        <div className="sq-wl-tabs" role="tablist" aria-label="Role worklists">
          {tabs.map((entry, index) => {
            const count = counts[entry.kind]?.count ?? (entry.kind === activeConfig.kind ? items.length : undefined);
            return (
              <button
                key={entry.kind}
                type="button"
                role="tab"
                aria-selected={entry.kind === activeConfig.kind}
                className="sq-wl-tab"
                onClick={() => setTab(entry.kind)}
              >
                {index < 9 ? <kbd>{index + 1}</kbd> : null}
                {entry.label}
                {count !== undefined ? (
                  <Badge
                    variant={count > 0 ? 'warning' : 'success'}
                    appearance="soft"
                    size="sm"
                    style={entry.kind === activeConfig.kind ? { backgroundColor: '#ffffff', color: '#15191a' } : undefined}
                  >
                    {count}
                  </Badge>
                ) : null}
              </button>
            );
          })}
        </div>

        {helpOpen ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
              <strong style={{ fontSize: 14 }}>Keyboard shortcuts</strong>
              <Button size="sm" variant="ghost" onClick={() => setHelpOpen(false)}>
                Close
              </Button>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 6, fontSize: 13, marginTop: 8 }}>
              <span><kbd>1</kbd>–<kbd>9</kbd> switch worklist</span>
              <span><kbd>/</kbd> or <kbd>f</kbd> focus filter</span>
              <span><kbd>b</kbd> focus barcode scan</span>
              <span><kbd>r</kbd> refresh worklist</span>
              <span><kbd>p</kbd> print handover sheet</span>
              <span><kbd>?</kbd> toggle this help</span>
              <span><kbd>Esc</kbd> clear filter / close help</span>
            </div>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <div
            className="sq-wl-toolbar"
            style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}
          >
            <div style={{ flex: '1 1 260px', maxWidth: 420 }}>
              <ScanField
                inputRef={scanInputRef}
                onScan={handleScan}
                disabled={!online}
                label="Barcode / MRN scan"
                buttonLabel="Find"
              />
            </div>
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)', paddingBottom: 10 }}>
              Scan a patient or order barcode, or press <kbd>/</kbd> to filter.
            </span>
          </div>

          {activeConfig.kind === 'front-desk' ? (
            <div style={{ marginBottom: 16 }}>
              <QueueDisplay items={items} title="Front desk queue" />
            </div>
          ) : null}

          {error ? (
            <div style={{ marginBottom: 12 }}>
              <StatusIndicator tone="critical" label={error} />
              <Button size="sm" variant="outline" onClick={() => void loadItems()}>
                Retry
              </Button>
            </div>
          ) : null}

          {loading && items.length === 0 ? (
            <StatusIndicator tone="information" label="Loading worklist..." />
          ) : (
            <WorklistTable
              items={filtered}
              query={query}
              onQueryChange={setQuery}
              searchInputRef={searchInputRef}
              selectedId={selectedId}
              onSelect={activeConfig.kind === 'billing' ? (item) => setSelectedId(item.id) : undefined}
              actionLabel={activeConfig.kind === 'billing' ? 'Open billing' : 'Open'}
              emptyText={query.trim() ? 'No rows match that filter or scan.' : 'Nothing pending on this worklist.'}
            />
          )}
        </ContentPanel>

        {activeConfig.kind === 'billing' && selectedItem ? (
          <ContentPanel>
            <Can anyOf="billing:collect:payment">
              <BillingPaymentForm
                key={selectedItem.id}
                apiFetch={apiFetch}
                item={selectedItem}
                onPaid={() => {
                  void loadItems(true);
                  void loadSummary();
                }}
              />
            </Can>
            <div style={{ marginTop: 10 }}>
              <Button size="sm" variant="ghost" onClick={() => setSelectedId(null)}>
                Clear selection
              </Button>
            </div>
          </ContentPanel>
        ) : null}

        {activeConfig.kind === 'front-desk' ? (
          <ContentPanel>
            <Can anyOf="reception:write:visit">
              <QuickVisitForm
                apiFetch={apiFetch}
                onCreated={() => {
                  void loadItems(true);
                  void loadSummary();
                }}
              />
            </Can>
          </ContentPanel>
        ) : null}

        {activeConfig.kind === 'ward-nurse' ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
            <Can anyOf="ipd:write:admission">
              <ContentPanel>
                <WardTransferForm
                  apiFetch={apiFetch}
                  onDone={() => {
                    void loadItems(true);
                    void loadSummary();
                  }}
                />
              </ContentPanel>
            </Can>
            <Can anyOf="ipd:request:admission">
              <ContentPanel>
                <AdmissionRequestForm
                  apiFetch={apiFetch}
                  onDone={() => {
                    void loadItems(true);
                    void loadSummary();
                  }}
                />
              </ContentPanel>
            </Can>
          </div>
        ) : null}

        {activeConfig.kind === 'insurance' ? (
          <Can anyOf="insurance:manage:claim">
            <ContentPanel>
              <InsurancePolicyForm
                apiFetch={apiFetch}
                onDone={() => {
                  void loadItems(true);
                  void loadSummary();
                }}
              />
            </ContentPanel>
          </Can>
        ) : null}
      </Stack>
    </div>
  );
}
