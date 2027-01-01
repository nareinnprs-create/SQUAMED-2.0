'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { statusLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ITEM_STATUSES = ['ACTIVE', 'QUARANTINED', 'EXPIRED'];

interface StockItem {
  id: string;
  itemCode: string;
  itemName: string;
  location: string;
  batchNo: string | null;
  expiryDate: string | null;
  quantity: number;
  reorderLevel: number;
  status: string;
}

interface FefoRun {
  id: string;
  requestRef: string;
  itemCode: string;
  requestedQty: number;
  allocatedQty: number;
  status: string;
  ranAt: string | null;
}

interface FefoLine {
  id: string;
  runId: string | null;
  stockItemId: string | null;
  batchNo: string | null;
  expiryDate: string | null;
  qty: number;
  status: string;
}

interface ReorderSuggestion {
  id: string;
  itemCode: string;
  location: string;
  currentQty: number;
  reorderLevel: number;
  suggestedQty: number;
  status: string;
}

interface ExpiryQuarantine {
  id: string;
  stockItemId: string | null;
  itemCode: string;
  expiryDate: string;
  quantity: number;
  status: string;
  actionedBy: string | null;
  actionedAt: string | null;
}

interface StockBillingRecon {
  id: string;
  businessDate: string;
  stockIssuedValueInr: number;
  billedValueInr: number;
  varianceInr: number;
  status: string;
  reconciledAt: string | null;
}

interface Summary {
  activeStockItems: number;
  completedFefoRuns: number;
  shortFefoLines: number;
  openReorderSuggestions: number;
  quarantinedItems: number;
  openRecons: number;
  varianceRecons: number;
}

const emptyItemForm = {
  itemCode: '',
  itemName: '',
  location: '',
  batchNo: '',
  expiryDate: '',
  quantity: '',
  reorderLevel: '',
};
const emptyRunForm = { requestRef: '', itemCode: '', requestedQty: '' };
const emptyLineForm = { runId: '', batchNo: '', expiryDate: '', qty: '' };
const emptyReorderForm = { itemCode: '', location: '', currentQty: '', reorderLevel: '', suggestedQty: '' };
const emptyQuarantineForm = { stockItemId: '', itemCode: '', expiryDate: '', quantity: '' };
const emptyReconForm = { businessDate: '', stockIssuedValueInr: '', billedValueInr: '' };

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'ALLOCATED', 'ORDERED', 'RELEASED', 'RECONCILED'].includes(upper)) return 'success';
  if (['EXPIRED', 'FAILED', 'SHORT', 'DISCARDED', 'VARIANCE'].includes(upper)) return 'critical';
  if (['OPEN', 'QUARANTINED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function InventoryEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('stock-items');
  const [items, setItems] = useState<StockItem[]>([]);
  const [runs, setRuns] = useState<FefoRun[]>([]);
  const [lines, setLines] = useState<FefoLine[]>([]);
  const [reorders, setReorders] = useState<ReorderSuggestion[]>([]);
  const [quarantine, setQuarantine] = useState<ExpiryQuarantine[]>([]);
  const [recons, setRecons] = useState<StockBillingRecon[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);

  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [lineForm, setLineForm] = useState(emptyLineForm);
  const [reorderForm, setReorderForm] = useState(emptyReorderForm);
  const [quarantineForm, setQuarantineForm] = useState(emptyQuarantineForm);
  const [reconForm, setReconForm] = useState(emptyReconForm);

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [it, rn, ln, ro, qr, rc, sum] = await Promise.all([
        tracked(failures, apiFetch<StockItem[]>('/inventory-engine/stock-items'), [] as StockItem[]),
        tracked(failures, apiFetch<FefoRun[]>('/inventory-engine/fefo-runs'), [] as FefoRun[]),
        tracked(failures, apiFetch<FefoLine[]>('/inventory-engine/fefo-lines'), [] as FefoLine[]),
        tracked(failures, apiFetch<ReorderSuggestion[]>('/inventory-engine/reorder-suggestions'), [] as ReorderSuggestion[]),
        tracked(failures, apiFetch<ExpiryQuarantine[]>('/inventory-engine/expiry-quarantine'), [] as ExpiryQuarantine[]),
        tracked(failures, apiFetch<StockBillingRecon[]>('/inventory-engine/stock-billing-recon'), [] as StockBillingRecon[]),
        tracked(failures, apiFetch<Summary>('/inventory-engine/summary'), null),
      ]);
      setItems(Array.isArray(it) ? it : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setLines(Array.isArray(ln) ? ln : []);
      setReorders(Array.isArray(ro) ? ro : []);
      setQuarantine(Array.isArray(qr) ? qr : []);
      setRecons(Array.isArray(rc) ? rc : []);
      setSummary(sum);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load inventory engine workspace');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['inventoryengine'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createItem() {
    const ok = await act('/inventory-engine/stock-items', 'item', {
      itemCode: itemForm.itemCode,
      itemName: itemForm.itemName,
      location: itemForm.location,
      batchNo: itemForm.batchNo || null,
      expiryDate: itemForm.expiryDate || null,
      quantity: Number(itemForm.quantity),
      reorderLevel: itemForm.reorderLevel ? Number(itemForm.reorderLevel) : 0,
    });
    if (ok) {
      setItemForm(emptyItemForm);
      setNotice('Stock item saved.');
    }
  }

  async function createRun() {
    const ok = await act('/inventory-engine/fefo-runs', 'run', {
      requestRef: runForm.requestRef,
      itemCode: runForm.itemCode,
      requestedQty: Number(runForm.requestedQty),
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('FEFO allocation completed.');
    }
  }

  async function createLine() {
    const ok = await act('/inventory-engine/fefo-lines', 'line', {
      runId: lineForm.runId || null,
      batchNo: lineForm.batchNo || null,
      expiryDate: lineForm.expiryDate || null,
      qty: Number(lineForm.qty),
    });
    if (ok) {
      setLineForm(emptyLineForm);
      setNotice('FEFO line saved.');
    }
  }

  async function createReorder() {
    const ok = await act('/inventory-engine/reorder-suggestions', 'reorder', {
      itemCode: reorderForm.itemCode,
      location: reorderForm.location,
      currentQty: reorderForm.currentQty ? Number(reorderForm.currentQty) : 0,
      reorderLevel: reorderForm.reorderLevel ? Number(reorderForm.reorderLevel) : 0,
      suggestedQty: reorderForm.suggestedQty ? Number(reorderForm.suggestedQty) : null,
    });
    if (ok) {
      setReorderForm(emptyReorderForm);
      setNotice('Reorder suggestion saved.');
    }
  }

  async function createQuarantine() {
    const ok = await act('/inventory-engine/expiry-quarantine', 'quarantine', {
      stockItemId: quarantineForm.stockItemId || null,
      itemCode: quarantineForm.itemCode,
      expiryDate: quarantineForm.expiryDate,
      quantity: Number(quarantineForm.quantity),
    });
    if (ok) {
      setQuarantineForm(emptyQuarantineForm);
      setNotice('Expiry quarantine recorded.');
    }
  }

  async function createRecon() {
    const ok = await act('/inventory-engine/stock-billing-recon', 'recon', {
      businessDate: reconForm.businessDate,
      stockIssuedValueInr: Number(reconForm.stockIssuedValueInr),
      billedValueInr: Number(reconForm.billedValueInr),
    });
    if (ok) {
      setReconForm(emptyReconForm);
      setNotice('Stock-billing reconciliation saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active stock items', value: String(summary.activeStockItems ?? 0) },
        { label: 'Completed FEFO runs', value: String(summary.completedFefoRuns ?? 0) },
        { label: 'Short FEFO lines', value: String(summary.shortFefoLines ?? 0) },
        { label: 'Open reorder suggestions', value: String(summary.openReorderSuggestions ?? 0) },
        { label: 'Quarantined items', value: String(summary.quarantinedItems ?? 0) },
        { label: 'Open reconciliations', value: String(summary.openRecons ?? 0) },
        { label: 'Variance reconciliations', value: String(summary.varianceRecons ?? 0) },
      ]
    : [];

  if (
    loading &&
    items.length === 0 &&
    runs.length === 0 &&
    lines.length === 0 &&
    reorders.length === 0 &&
    quarantine.length === 0 &&
    recons.length === 0 &&
    !summary
  ) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Inventory FEFO & Reorder Engine')}
        description="FEFO batch allocation, reorder suggestions, expiry quarantine and stock-billing reconciliation."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="stock-items">Stock items</TabsTrigger>
            <TabsTrigger value="fefo-runs">FEFO runs</TabsTrigger>
            <TabsTrigger value="fefo-lines">FEFO lines</TabsTrigger>
            <TabsTrigger value="reorder">Reorder suggestions</TabsTrigger>
            <TabsTrigger value="quarantine">Expiry quarantine</TabsTrigger>
            <TabsTrigger value="recon">Stock-billing recon</TabsTrigger>
          </TabsList>

          <TabsContent value="stock-items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Qty</TableHead>
                      <TableHead>Reorder level</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {items.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No stock items recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {items.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemCode}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.expiryDate ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.reorderLevel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inventoryengine:write:inventory">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {ITEM_STATUSES.filter((s) => s !== row.status).map((next) => (
                                <Button
                                  key={next}
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `item-${row.id}`}
                                  onClick={() => void act(`/inventory-engine/stock-items/${row.id}/status`, `item-${row.id}`, { status: next }, 'PATCH')}
                                >
                                  Mark {next.toLowerCase()}
                                </Button>
                              ))}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:write:inventory">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add stock item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item code" value={itemForm.itemCode} onChange={(e) => setItemForm({ ...itemForm, itemCode: e.target.value })} />
                      <Input label="Item name" value={itemForm.itemName} onChange={(e) => setItemForm({ ...itemForm, itemName: e.target.value })} />
                      <Input label="Location" value={itemForm.location} onChange={(e) => setItemForm({ ...itemForm, location: e.target.value })} />
                      <Input label="Batch number" value={itemForm.batchNo} onChange={(e) => setItemForm({ ...itemForm, batchNo: e.target.value })} />
                      <Input label="Expiry date" type="date" value={itemForm.expiryDate} onChange={(e) => setItemForm({ ...itemForm, expiryDate: e.target.value })} />
                      <Input label="Quantity" value={itemForm.quantity} onChange={(e) => setItemForm({ ...itemForm, quantity: e.target.value })} />
                      <Input label="Reorder level" value={itemForm.reorderLevel} onChange={(e) => setItemForm({ ...itemForm, reorderLevel: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'item' || !itemForm.itemCode.trim() || !itemForm.itemName.trim() || !itemForm.location.trim() || !itemForm.quantity.trim()}
                        onClick={() => void createItem()}
                      >
                        Create stock item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fefo-runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Request ref</TableHead>
                      <TableHead>Item code</TableHead>
                      <TableHead>Requested qty</TableHead>
                      <TableHead>Allocated qty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No FEFO runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.requestRef}</TableCell>
                        <TableCell>{row.itemCode}</TableCell>
                        <TableCell>{row.requestedQty}</TableCell>
                        <TableCell>{row.allocatedQty}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:write:inventory">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Run FEFO allocation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Request reference" value={runForm.requestRef} onChange={(e) => setRunForm({ ...runForm, requestRef: e.target.value })} />
                      <Input label="FEFO item code" value={runForm.itemCode} onChange={(e) => setRunForm({ ...runForm, itemCode: e.target.value })} />
                      <Input label="Requested quantity" value={runForm.requestedQty} onChange={(e) => setRunForm({ ...runForm, requestedQty: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'run' || !runForm.requestRef.trim() || !runForm.itemCode.trim() || !runForm.requestedQty.trim()}
                        onClick={() => void createRun()}
                      >
                        Run FEFO
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fefo-lines">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Stock item</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Qty</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {lines.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No FEFO lines recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {lines.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.runId ? row.runId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.stockItemId ? row.stockItemId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.expiryDate ?? '-'}</TableCell>
                        <TableCell>{row.qty}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:write:inventory">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add FEFO line</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Line run ID" value={lineForm.runId} onChange={(e) => setLineForm({ ...lineForm, runId: e.target.value })} />
                      <Input label="Line batch" value={lineForm.batchNo} onChange={(e) => setLineForm({ ...lineForm, batchNo: e.target.value })} />
                      <Input label="Line expiry" type="date" value={lineForm.expiryDate} onChange={(e) => setLineForm({ ...lineForm, expiryDate: e.target.value })} />
                      <Input label="Line quantity" value={lineForm.qty} onChange={(e) => setLineForm({ ...lineForm, qty: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'line' || !lineForm.qty.trim()} onClick={() => void createLine()}>
                        Create FEFO line
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reorder">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item code</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Current qty</TableHead>
                      <TableHead>Reorder level</TableHead>
                      <TableHead>Suggested qty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reorders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No reorder suggestions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reorders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemCode}</TableCell>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.currentQty}</TableCell>
                        <TableCell>{row.reorderLevel}</TableCell>
                        <TableCell>{row.suggestedQty}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="inventoryengine:manage:reorder">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `reorder-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/reorder-suggestions/${row.id}/status`, `reorder-${row.id}`, { status: 'ORDERED' }, 'PATCH')}
                                  >
                                    Mark ordered
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `reorder-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/reorder-suggestions/${row.id}/status`, `reorder-${row.id}`, { status: 'IGNORED' }, 'PATCH')}
                                  >
                                    Ignore
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:manage:reorder">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add reorder suggestion</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reorder item code" value={reorderForm.itemCode} onChange={(e) => setReorderForm({ ...reorderForm, itemCode: e.target.value })} />
                      <Input label="Reorder location" value={reorderForm.location} onChange={(e) => setReorderForm({ ...reorderForm, location: e.target.value })} />
                      <Input label="Reorder current qty" value={reorderForm.currentQty} onChange={(e) => setReorderForm({ ...reorderForm, currentQty: e.target.value })} />
                      <Input label="Reorder threshold" value={reorderForm.reorderLevel} onChange={(e) => setReorderForm({ ...reorderForm, reorderLevel: e.target.value })} />
                      <Input label="Reorder suggested qty" value={reorderForm.suggestedQty} onChange={(e) => setReorderForm({ ...reorderForm, suggestedQty: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'reorder' || !reorderForm.itemCode.trim() || !reorderForm.location.trim()}
                        onClick={() => void createReorder()}
                      >
                        Create reorder suggestion
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="quarantine">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item code</TableHead>
                      <TableHead>Expiry date</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actioned at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {quarantine.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No expiry quarantine records.</TableCell>
                      </TableRow>
                    ) : null}
                    {quarantine.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemCode}</TableCell>
                        <TableCell>{row.expiryDate}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>{row.actionedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="inventoryengine:write:inventory">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUARANTINED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `q-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/expiry-quarantine/${row.id}/status`, `q-${row.id}`, { status: 'DISCARDED' }, 'PATCH')}
                                  >
                                    Discard
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `q-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/expiry-quarantine/${row.id}/status`, `q-${row.id}`, { status: 'RELEASED' }, 'PATCH')}
                                  >
                                    Release
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:write:inventory">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Quarantine expired stock</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Quarantine stock item ID" value={quarantineForm.stockItemId} onChange={(e) => setQuarantineForm({ ...quarantineForm, stockItemId: e.target.value })} />
                      <Input label="Quarantine item code" value={quarantineForm.itemCode} onChange={(e) => setQuarantineForm({ ...quarantineForm, itemCode: e.target.value })} />
                      <Input label="Quarantine expiry" type="date" value={quarantineForm.expiryDate} onChange={(e) => setQuarantineForm({ ...quarantineForm, expiryDate: e.target.value })} />
                      <Input label="Quarantine quantity" value={quarantineForm.quantity} onChange={(e) => setQuarantineForm({ ...quarantineForm, quantity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'quarantine' || !quarantineForm.itemCode.trim() || !quarantineForm.expiryDate || !quarantineForm.quantity.trim()}
                        onClick={() => void createQuarantine()}
                      >
                        Create quarantine record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="recon">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Business date</TableHead>
                      <TableHead>Stock issued (INR)</TableHead>
                      <TableHead>Billed (INR)</TableHead>
                      <TableHead>Variance (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reconciled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recons.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No stock-billing reconciliations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {recons.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.businessDate}</TableCell>
                        <TableCell>{row.stockIssuedValueInr}</TableCell>
                        <TableCell>{row.billedValueInr}</TableCell>
                        <TableCell>{row.varianceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>{row.reconciledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="inventoryengine:write:inventory">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `recon-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/stock-billing-recon/${row.id}/status`, `recon-${row.id}`, { status: 'RECONCILED' }, 'PATCH')}
                                  >
                                    Mark reconciled
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `recon-${row.id}`}
                                    onClick={() => void act(`/inventory-engine/stock-billing-recon/${row.id}/status`, `recon-${row.id}`, { status: 'VARIANCE' }, 'PATCH')}
                                  >
                                    Flag variance
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="inventoryengine:write:inventory">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add stock-billing reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Recon business date" type="date" value={reconForm.businessDate} onChange={(e) => setReconForm({ ...reconForm, businessDate: e.target.value })} />
                      <Input label="Stock issued value (INR)" value={reconForm.stockIssuedValueInr} onChange={(e) => setReconForm({ ...reconForm, stockIssuedValueInr: e.target.value })} />
                      <Input label="Billed value (INR)" value={reconForm.billedValueInr} onChange={(e) => setReconForm({ ...reconForm, billedValueInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'recon' || !reconForm.businessDate || !reconForm.stockIssuedValueInr.trim() || !reconForm.billedValueInr.trim()}
                        onClick={() => void createRecon()}
                      >
                        Create reconciliation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
