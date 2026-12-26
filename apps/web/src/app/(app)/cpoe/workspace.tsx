'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ORDER_TYPES = ['DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET'];
const PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];

interface OrderSet {
  id: string;
  code: string;
  name: string;
  specialty: string | null;
  description: string | null;
  active: boolean;
}

interface OrderSetItem {
  id: string;
  orderSetId: string;
  orderType: string;
  itemName: string;
  dose: string | null;
  route: string | null;
  frequency: string | null;
  durationDays: number | null;
  instructions: string | null;
}

interface CpoeOrder {
  id: string;
  patientId: string;
  orderSetId: string | null;
  orderType: string;
  itemName: string;
  dose: string | null;
  route: string | null;
  frequency: string | null;
  priority: string;
  status: string;
  allergyChecked: boolean;
  renalChecked: boolean;
  paediatricChecked: boolean;
  overrideReason: string | null;
  orderedAt: string | null;
}

interface EmarAdmin {
  id: string;
  cpoeOrderId: string;
  patientId: string;
  administeredBy: string | null;
  administeredAt: string | null;
  dose: string | null;
  route: string | null;
  status: string;
  barcodeVerified: boolean;
  witnessId: string | null;
  notes: string | null;
}

interface BcmaScan {
  id: string;
  patientId: string;
  emarAdministrationId: string | null;
  wristbandCode: string;
  drugBarcode: string;
  result: string;
  scannedBy: string | null;
  scannedAt: string | null;
}

interface CriticalResult {
  id: string;
  patientId: string;
  orderType: string;
  resultSummary: string;
  criticalValue: string | null;
  status: string;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  readBackBy: string | null;
  escalatedTo: string | null;
  escalatedAt: string | null;
}

interface Summary {
  orderSets: number;
  activeOrderSets: number;
  activeOrders: number;
  completedOrders: number;
  emarDue: number;
  emarAdministered: number;
  bcmaMismatches: number;
  openCriticalResults: number;
  escalatedCriticalResults: number;
}

const emptyOrderSetForm = { code: '', name: '', specialty: '', description: '' };
const emptyItemForm = { orderType: 'DRUG', itemName: '', dose: '', route: '', frequency: '', durationDays: '', instructions: '' };
const emptyOrderForm = {
  patientId: '',
  orderType: 'DRUG',
  itemName: '',
  dose: '',
  route: '',
  frequency: '',
  priority: 'ROUTINE',
  allergyChecked: false,
  renalChecked: false,
  paediatricChecked: false,
  overrideReason: '',
};
const emptyEmarForm = { cpoeOrderId: '', patientId: '', dose: '', route: '', notes: '' };
const emptyBcmaForm = { patientId: '', emarAdministrationId: '', wristbandCode: '', drugBarcode: '' };
const emptyCriticalForm = { patientId: '', orderType: 'LAB', resultSummary: '', criticalValue: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'ADMINISTERED', 'ACKNOWLEDGED', 'MATCH', 'CLOSED'].includes(upper)) return 'success';
  if (['CANCELLED', 'REFUSED', 'MISSED', 'MISMATCH'].includes(upper)) return 'critical';
  if (['ORDERED', 'DUE', 'OPEN', 'HELD', 'ESCALATED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function CpoeWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('order-sets');
  const [orderSets, setOrderSets] = useState<OrderSet[]>([]);
  const [selectedSetId, setSelectedSetId] = useState<string | null>(null);
  const [items, setItems] = useState<OrderSetItem[]>([]);
  const [orders, setOrders] = useState<CpoeOrder[]>([]);
  const [emar, setEmar] = useState<EmarAdmin[]>([]);
  const [scans, setScans] = useState<BcmaScan[]>([]);
  const [critical, setCritical] = useState<CriticalResult[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [orderSetForm, setOrderSetForm] = useState(emptyOrderSetForm);
  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [orderForm, setOrderForm] = useState(emptyOrderForm);
  const [emarForm, setEmarForm] = useState(emptyEmarForm);
  const [bcmaForm, setBcmaForm] = useState(emptyBcmaForm);
  const [criticalForm, setCriticalForm] = useState(emptyCriticalForm);
  const [readBackBy, setReadBackBy] = useState('');
  const [escalateTo, setEscalateTo] = useState('');

  const load = useCallback(async () => {
    try {
      const [os, ord, em, sc, cr, sum] = await Promise.all([
        apiFetch<OrderSet[]>('/cpoe-ops/order-sets').catch(() => [] as OrderSet[]),
        apiFetch<CpoeOrder[]>('/cpoe-ops/orders').catch(() => [] as CpoeOrder[]),
        apiFetch<EmarAdmin[]>('/cpoe-ops/emar').catch(() => [] as EmarAdmin[]),
        apiFetch<BcmaScan[]>('/cpoe-ops/bcma').catch(() => [] as BcmaScan[]),
        apiFetch<CriticalResult[]>('/cpoe-ops/critical-results').catch(() => [] as CriticalResult[]),
        apiFetch<Summary>('/cpoe-ops/summary').catch(() => null),
      ]);
      setOrderSets(Array.isArray(os) ? os : []);
      setOrders(Array.isArray(ord) ? ord : []);
      setEmar(Array.isArray(em) ? em : []);
      setScans(Array.isArray(sc) ? sc : []);
      setCritical(Array.isArray(cr) ? cr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load CPOE workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['cpoeops'], load);

  async function loadItems(orderSetId: string) {
    setSelectedSetId(orderSetId);
    try {
      const rows = await apiFetch<OrderSetItem[]>(`/cpoe-ops/order-sets/${orderSetId}/items`);
      setItems(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load order set items');
    }
  }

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

  async function createOrderSet() {
    const ok = await act('/cpoe-ops/order-sets', 'order-set', {
      code: orderSetForm.code,
      name: orderSetForm.name,
      specialty: orderSetForm.specialty || null,
      description: orderSetForm.description || null,
    });
    if (ok) {
      setOrderSetForm(emptyOrderSetForm);
      setNotice('Order set created.');
    }
  }

  async function createItem() {
    if (!selectedSetId) return;
    const ok = await act(`/cpoe-ops/order-sets/${selectedSetId}/items`, 'item', {
      orderType: itemForm.orderType,
      itemName: itemForm.itemName,
      dose: itemForm.dose || null,
      route: itemForm.route || null,
      frequency: itemForm.frequency || null,
      durationDays: itemForm.durationDays ? Number(itemForm.durationDays) : null,
      instructions: itemForm.instructions || null,
    });
    if (ok) {
      setItemForm(emptyItemForm);
      await loadItems(selectedSetId);
      setNotice('Order set item added.');
    }
  }

  async function createOrder() {
    const ok = await act('/cpoe-ops/orders', 'order', {
      patientId: orderForm.patientId,
      orderType: orderForm.orderType,
      itemName: orderForm.itemName,
      dose: orderForm.dose || null,
      route: orderForm.route || null,
      frequency: orderForm.frequency || null,
      priority: orderForm.priority,
      allergyChecked: orderForm.allergyChecked,
      renalChecked: orderForm.renalChecked,
      paediatricChecked: orderForm.paediatricChecked,
      overrideReason: orderForm.overrideReason || null,
    });
    if (ok) {
      setOrderForm(emptyOrderForm);
      setNotice('Order placed.');
    }
  }

  async function createEmar() {
    const ok = await act('/cpoe-ops/emar', 'emar', {
      cpoeOrderId: emarForm.cpoeOrderId,
      patientId: emarForm.patientId || null,
      dose: emarForm.dose || null,
      route: emarForm.route || null,
      notes: emarForm.notes || null,
    });
    if (ok) {
      setEmarForm(emptyEmarForm);
      setNotice('eMAR record created.');
    }
  }

  async function submitScan() {
    const ok = await act('/cpoe-ops/bcma/scan', 'bcma', {
      patientId: bcmaForm.patientId,
      emarAdministrationId: bcmaForm.emarAdministrationId || null,
      wristbandCode: bcmaForm.wristbandCode,
      drugBarcode: bcmaForm.drugBarcode || null,
    });
    if (ok) setNotice('BCMA scan recorded.');
  }

  async function createCritical() {
    const ok = await act('/cpoe-ops/critical-results', 'critical', {
      patientId: criticalForm.patientId,
      orderType: criticalForm.orderType,
      resultSummary: criticalForm.resultSummary,
      criticalValue: criticalForm.criticalValue || null,
    });
    if (ok) {
      setCriticalForm(emptyCriticalForm);
      setNotice('Critical result logged.');
    }
  }

  const cards = summary
    ? [
        { label: 'Order sets', value: String(summary.orderSets ?? 0) },
        { label: 'Active orders', value: String(summary.activeOrders ?? 0) },
        { label: 'eMAR due', value: String(summary.emarDue ?? 0) },
        { label: 'BCMA mismatches', value: String(summary.bcmaMismatches ?? 0) },
        { label: 'Open critical results', value: String(summary.openCriticalResults ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('CPOE, eMAR & Critical Results')}
        description="Computerised provider order entry, medication administration, barcode verification and critical result closed loop."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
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
            <TabsTrigger value="order-sets">Order sets</TabsTrigger>
            <TabsTrigger value="orders">Orders</TabsTrigger>
            <TabsTrigger value="emar">eMAR</TabsTrigger>
            <TabsTrigger value="bcma">BCMA</TabsTrigger>
            <TabsTrigger value="critical">Critical results</TabsTrigger>
          </TabsList>

          <TabsContent value="order-sets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Active</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orderSets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No order sets configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {orderSets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.code}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Button size="sm" variant="outline" onClick={() => void loadItems(row.id)}>
                            View items
                          </Button>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              {selectedSetId ? (
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Order set items</h2>
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Type</TableHead>
                        <TableHead>Item</TableHead>
                        <TableHead>Dose</TableHead>
                        <TableHead>Route</TableHead>
                        <TableHead>Frequency</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {items.length === 0 ? (
                        <TableRow>
                          <TableCell colSpan={5}>No items in this order set.</TableCell>
                        </TableRow>
                      ) : null}
                      {items.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.orderType}</TableCell>
                          <TableCell>{row.itemName}</TableCell>
                          <TableCell>{row.dose ?? '-'}</TableCell>
                          <TableCell>{row.route ?? '-'}</TableCell>
                          <TableCell>{row.frequency ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>

                  <Can anyOf="cpoeops:write:order">
                    <div style={{ display: 'grid', gap: 10, marginTop: 12 }}>
                      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
                        <Select label="Item order type" value={itemForm.orderType} onChange={(e) => setItemForm({ ...itemForm, orderType: e.target.value })}>
                          {ORDER_TYPES.map((ot) => (
                            <option key={ot} value={ot}>
                              {ot}
                            </option>
                          ))}
                        </Select>
                        <Input label="Item name" value={itemForm.itemName} onChange={(e) => setItemForm({ ...itemForm, itemName: e.target.value })} />
                        <Input label="Item dose" value={itemForm.dose} onChange={(e) => setItemForm({ ...itemForm, dose: e.target.value })} />
                        <Input label="Item route" value={itemForm.route} onChange={(e) => setItemForm({ ...itemForm, route: e.target.value })} />
                        <Input label="Item frequency" value={itemForm.frequency} onChange={(e) => setItemForm({ ...itemForm, frequency: e.target.value })} />
                      </div>
                      <div>
                        <Button disabled={busy === 'item' || !itemForm.itemName.trim()} onClick={() => void createItem()}>
                          Add item
                        </Button>
                      </div>
                    </div>
                  </Can>
                </ContentPanel>
              ) : null}

              <Can anyOf="cpoeops:write:order">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New order set</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Order set code" value={orderSetForm.code} onChange={(e) => setOrderSetForm({ ...orderSetForm, code: e.target.value })} />
                      <Input label="Order set name" value={orderSetForm.name} onChange={(e) => setOrderSetForm({ ...orderSetForm, name: e.target.value })} />
                      <Input label="Order set specialty" value={orderSetForm.specialty} onChange={(e) => setOrderSetForm({ ...orderSetForm, specialty: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Order set description"
                      rows={2}
                      value={orderSetForm.description}
                      onChange={(e) => setOrderSetForm({ ...orderSetForm, description: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'order-set' || !orderSetForm.code.trim() || !orderSetForm.name.trim()}
                        onClick={() => void createOrderSet()}
                      >
                        Create order set
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="orders">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Dose / route</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Checks</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No orders placed.</TableCell>
                      </TableRow>
                    ) : null}
                    {orders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>
                          {row.dose ?? '-'} / {row.route ?? '-'}
                        </TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          {row.allergyChecked ? 'Allergy ' : ''}
                          {row.renalChecked ? 'Renal ' : ''}
                          {row.paediatricChecked ? 'Paediatric' : ''}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="cpoeops:write:order">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'ORDERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `order-${row.id}`}
                                  onClick={() => void act(`/cpoe-ops/orders/${row.id}/status`, `order-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge order
                                </Button>
                              ) : null}
                              {['ORDERED', 'ACKNOWLEDGED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `order-${row.id}`}
                                  onClick={() => void act(`/cpoe-ops/orders/${row.id}/status`, `order-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['ACKNOWLEDGED', 'IN_PROGRESS', 'HELD'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `order-${row.id}`}
                                  onClick={() => void act(`/cpoe-ops/orders/${row.id}/status`, `order-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['ORDERED', 'ACKNOWLEDGED', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/cpoe-ops/orders/${row.id}/status`, `order-${row.id}`, { status: 'HELD' }, 'PATCH')}
                                  >
                                    Hold
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/cpoe-ops/orders/${row.id}/status`, `order-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel order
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

              <Can anyOf="cpoeops:write:order">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10 }}>
                      <Input label="Order patient ID" value={orderForm.patientId} onChange={(e) => setOrderForm({ ...orderForm, patientId: e.target.value })} />
                      <Select label="Order type" value={orderForm.orderType} onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}>
                        {ORDER_TYPES.map((ot) => (
                          <option key={ot} value={ot}>
                            {ot}
                          </option>
                        ))}
                      </Select>
                      <Input label="Order item name" value={orderForm.itemName} onChange={(e) => setOrderForm({ ...orderForm, itemName: e.target.value })} />
                      <Input label="Order dose" value={orderForm.dose} onChange={(e) => setOrderForm({ ...orderForm, dose: e.target.value })} />
                      <Input label="Order route" value={orderForm.route} onChange={(e) => setOrderForm({ ...orderForm, route: e.target.value })} />
                      <Input label="Order frequency" value={orderForm.frequency} onChange={(e) => setOrderForm({ ...orderForm, frequency: e.target.value })} />
                      <Select label="Order priority" value={orderForm.priority} onChange={(e) => setOrderForm({ ...orderForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={orderForm.allergyChecked}
                          onChange={(e) => setOrderForm({ ...orderForm, allergyChecked: e.target.checked })}
                        />
                        Allergy checked
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={orderForm.renalChecked}
                          onChange={(e) => setOrderForm({ ...orderForm, renalChecked: e.target.checked })}
                        />
                        Renal checked
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={orderForm.paediatricChecked}
                          onChange={(e) => setOrderForm({ ...orderForm, paediatricChecked: e.target.checked })}
                        />
                        Paediatric checked
                      </label>
                    </div>
                    <Input label="Override reason" value={orderForm.overrideReason} onChange={(e) => setOrderForm({ ...orderForm, overrideReason: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'order' || !orderForm.patientId.trim() || !orderForm.itemName.trim()}
                        onClick={() => void createOrder()}
                      >
                        Place order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="emar">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Order</TableHead>
                      <TableHead>Dose / route</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Barcode verified</TableHead>
                      <TableHead>Administered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {emar.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No medication administration records.</TableCell>
                      </TableRow>
                    ) : null}
                    {emar.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.cpoeOrderId.slice(0, 8)}</TableCell>
                        <TableCell>
                          {row.dose ?? '-'} / {row.route ?? '-'}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.barcodeVerified ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.administeredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="cpoeops:write:emar">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'DUE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `emar-${row.id}`}
                                  onClick={() => void act(`/cpoe-ops/emar/${row.id}/status`, `emar-${row.id}`, { status: 'ADMINISTERED' }, 'PATCH')}
                                >
                                  Administer
                                </Button>
                              ) : null}
                              {row.status === 'DUE' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `emar-${row.id}`}
                                    onClick={() => void act(`/cpoe-ops/emar/${row.id}/status`, `emar-${row.id}`, { status: 'HELD' }, 'PATCH')}
                                  >
                                    Hold dose
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `emar-${row.id}`}
                                    onClick={() => void act(`/cpoe-ops/emar/${row.id}/status`, `emar-${row.id}`, { status: 'REFUSED' }, 'PATCH')}
                                  >
                                    Refused
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'HELD' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `emar-${row.id}`}
                                  onClick={() => void act(`/cpoe-ops/emar/${row.id}/status`, `emar-${row.id}`, { status: 'ADMINISTERED' }, 'PATCH')}
                                >
                                  Administer
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="cpoeops:write:emar">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New eMAR record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="eMAR order ID" value={emarForm.cpoeOrderId} onChange={(e) => setEmarForm({ ...emarForm, cpoeOrderId: e.target.value })} />
                      <Input label="eMAR patient ID" value={emarForm.patientId} onChange={(e) => setEmarForm({ ...emarForm, patientId: e.target.value })} />
                      <Input label="eMAR dose" value={emarForm.dose} onChange={(e) => setEmarForm({ ...emarForm, dose: e.target.value })} />
                      <Input label="eMAR route" value={emarForm.route} onChange={(e) => setEmarForm({ ...emarForm, route: e.target.value })} />
                    </div>
                    <Input label="eMAR notes" value={emarForm.notes} onChange={(e) => setEmarForm({ ...emarForm, notes: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'emar' || !emarForm.cpoeOrderId.trim()} onClick={() => void createEmar()}>
                        Create eMAR record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bcma">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Wristband</TableHead>
                      <TableHead>Drug barcode</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Scanned at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scans.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No BCMA scans recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {scans.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.wristbandCode}</TableCell>
                        <TableCell>{row.drugBarcode || '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.scannedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="cpoeops:write:emar">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scan wristband & drug barcode</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="BCMA patient ID" value={bcmaForm.patientId} onChange={(e) => setBcmaForm({ ...bcmaForm, patientId: e.target.value })} />
                      <Input
                        label="BCMA eMAR ID"
                        value={bcmaForm.emarAdministrationId}
                        onChange={(e) => setBcmaForm({ ...bcmaForm, emarAdministrationId: e.target.value })}
                      />
                      <Input label="Wristband code" value={bcmaForm.wristbandCode} onChange={(e) => setBcmaForm({ ...bcmaForm, wristbandCode: e.target.value })} />
                      <Input label="Drug barcode" value={bcmaForm.drugBarcode} onChange={(e) => setBcmaForm({ ...bcmaForm, drugBarcode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'bcma' || !bcmaForm.patientId.trim() || !bcmaForm.wristbandCode.trim()}
                        onClick={() => void submitScan()}
                      >
                        Scan barcode
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="critical">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10, marginBottom: 12 }}>
                  <Input label="Read-back by" value={readBackBy} onChange={(e) => setReadBackBy(e.target.value)} />
                  <Input label="Escalate to" value={escalateTo} onChange={(e) => setEscalateTo(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Summary</TableHead>
                      <TableHead>Critical value</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Acknowledged</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {critical.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No critical results logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {critical.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.resultSummary}</TableCell>
                        <TableCell>{row.criticalValue ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.acknowledgedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="cpoeops:manage:critical">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {['OPEN', 'ESCALATED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `critical-${row.id}` || !readBackBy.trim()}
                                  onClick={() =>
                                    void act(`/cpoe-ops/critical-results/${row.id}/acknowledge`, `critical-${row.id}`, {
                                      readBackBy: readBackBy.trim(),
                                    })
                                  }
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {['OPEN', 'ACKNOWLEDGED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `critical-${row.id}` || !escalateTo.trim()}
                                  onClick={() =>
                                    void act(`/cpoe-ops/critical-results/${row.id}/escalate`, `critical-${row.id}`, {
                                      escalatedTo: escalateTo.trim(),
                                    })
                                  }
                                >
                                  Escalate
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="cpoeops:manage:critical">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log critical result</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Critical patient ID" value={criticalForm.patientId} onChange={(e) => setCriticalForm({ ...criticalForm, patientId: e.target.value })} />
                      <Select label="Critical order type" value={criticalForm.orderType} onChange={(e) => setCriticalForm({ ...criticalForm, orderType: e.target.value })}>
                        {ORDER_TYPES.map((ot) => (
                          <option key={ot} value={ot}>
                            {ot}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Critical value"
                        value={criticalForm.criticalValue}
                        onChange={(e) => setCriticalForm({ ...criticalForm, criticalValue: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Result summary"
                      rows={2}
                      value={criticalForm.resultSummary}
                      onChange={(e) => setCriticalForm({ ...criticalForm, resultSummary: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'critical' || !criticalForm.patientId.trim() || !criticalForm.resultSummary.trim()}
                        onClick={() => void createCritical()}
                      >
                        Log critical result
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
