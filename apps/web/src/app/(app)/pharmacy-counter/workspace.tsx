'use client';

import { useCallback, useEffect, useState } from 'react';
import {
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
import { PharmacyDispensePanel } from '@/components/ux/pharmacy-dispense-panel';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const PRIORITIES = ['LOW', 'NORMAL', 'HIGH', 'URGENT'];

interface QueueRow {
  id: string;
  patientId: string | null;
  prescriptionRef: string | null;
  priority: string;
  status: string;
  queuedAt: string | null;
  calledAt: string | null;
}

interface ItemRow {
  id: string;
  queueId: string | null;
  patientId: string | null;
  drugName: string;
  dose: string | null;
  quantity: number;
  batchNo: string | null;
  expiryDate: string | null;
  barcode: string | null;
  status: string;
}

interface FefoRow {
  id: string;
  dispenseItemId: string | null;
  batchNo: string;
  expiryDate: string;
  quantity: number;
  status: string;
}

interface SubstitutionRow {
  id: string;
  dispenseItemId: string | null;
  originalDrug: string;
  genericDrug: string;
  status: string;
  acceptedBy: string | null;
  acceptedAt: string | null;
}

interface LabelRow {
  id: string;
  queueId: string | null;
  patientId: string | null;
  labelText: string | null;
  status: string;
  printedAt: string | null;
}

interface BillRow {
  id: string;
  queueId: string | null;
  patientId: string | null;
  amountInr: number;
  invoiceRef: string | null;
  status: string;
  billedAt: string | null;
}

interface WardIndentRow {
  id: string;
  ward: string;
  itemName: string;
  quantity: number;
  status: string;
  fulfilledAt: string | null;
}

interface NdpsRow {
  id: string;
  patientId: string | null;
  drugName: string;
  quantity: number;
  witnessName: string | null;
  status: string;
  dispensedAt: string | null;
}

interface Summary {
  waitingQueue: number;
  calledQueue: number;
  pendingItems: number;
  dispensedItems: number;
  allocatedFefo: number;
  suggestedSubstitutions: number;
  queuedLabels: number;
  pendingBills: number;
  requestedWardIndents: number;
  recordedNdps: number;
}

const emptyQueueForm = { patientId: '', prescriptionRef: '', priority: 'NORMAL' };
const emptyItemForm = {
  queueId: '',
  patientId: '',
  drugName: '',
  dose: '',
  quantity: '',
  batchNo: '',
  expiryDate: '',
  barcode: '',
};
const emptyFefoForm = { dispenseItemId: '', batchNo: '', expiryDate: '', quantity: '' };
const emptySubForm = { dispenseItemId: '', originalDrug: '', genericDrug: '' };
const emptyLabelForm = { queueId: '', patientId: '', labelText: '' };
const emptyBillForm = { queueId: '', patientId: '', amountInr: '', invoiceRef: '' };
const emptyWardForm = { ward: '', itemName: '', quantity: '' };
const emptyNdpsForm = { patientId: '', drugName: '', quantity: '', witnessName: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'DISPENSED', 'CONSUMED', 'ACCEPTED', 'PRINTED', 'BILLED', 'FULFILLED', 'VERIFIED'].includes(upper)) return 'success';
  if (['OUT_OF_STOCK', 'REJECTED', 'FAILED', 'CANCELLED'].includes(upper)) return 'critical';
  if (['WAITING', 'PENDING', 'SUGGESTED', 'QUEUED', 'REQUESTED', 'RECORDED'].includes(upper)) return 'warning';
  if (['CALLED', 'DISPENSING', 'ALLOCATED'].includes(upper)) return 'information';
  return 'neutral';
}

export function PharmacyCounterWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('queue');
  const [queue, setQueue] = useState<QueueRow[]>([]);
  const [items, setItems] = useState<ItemRow[]>([]);
  const [fefo, setFefo] = useState<FefoRow[]>([]);
  const [substitutions, setSubstitutions] = useState<SubstitutionRow[]>([]);
  const [labels, setLabels] = useState<LabelRow[]>([]);
  const [bills, setBills] = useState<BillRow[]>([]);
  const [wardIndents, setWardIndents] = useState<WardIndentRow[]>([]);
  const [ndps, setNdps] = useState<NdpsRow[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [scanCode, setScanCode] = useState<string | null>(null);

  const [queueForm, setQueueForm] = useState(emptyQueueForm);
  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [fefoForm, setFefoForm] = useState(emptyFefoForm);
  const [subForm, setSubForm] = useState(emptySubForm);
  const [labelForm, setLabelForm] = useState(emptyLabelForm);
  const [billForm, setBillForm] = useState(emptyBillForm);
  const [wardForm, setWardForm] = useState(emptyWardForm);
  const [ndpsForm, setNdpsForm] = useState(emptyNdpsForm);

  const load = useCallback(async () => {
    try {
      const [q, it, fe, su, la, bi, wa, nd, sum] = await Promise.all([
        apiFetch<QueueRow[]>('/pharmacy-counter/queue').catch(() => [] as QueueRow[]),
        apiFetch<ItemRow[]>('/pharmacy-counter/items').catch(() => [] as ItemRow[]),
        apiFetch<FefoRow[]>('/pharmacy-counter/fefo').catch(() => [] as FefoRow[]),
        apiFetch<SubstitutionRow[]>('/pharmacy-counter/substitutions').catch(() => [] as SubstitutionRow[]),
        apiFetch<LabelRow[]>('/pharmacy-counter/labels').catch(() => [] as LabelRow[]),
        apiFetch<BillRow[]>('/pharmacy-counter/bills').catch(() => [] as BillRow[]),
        apiFetch<WardIndentRow[]>('/pharmacy-counter/ward-indents').catch(() => [] as WardIndentRow[]),
        apiFetch<NdpsRow[]>('/pharmacy-counter/ndps').catch(() => [] as NdpsRow[]),
        apiFetch<Summary>('/pharmacy-counter/summary').catch(() => null),
      ]);
      setQueue(Array.isArray(q) ? q : []);
      setItems(Array.isArray(it) ? it : []);
      setFefo(Array.isArray(fe) ? fe : []);
      setSubstitutions(Array.isArray(su) ? su : []);
      setLabels(Array.isArray(la) ? la : []);
      setBills(Array.isArray(bi) ? bi : []);
      setWardIndents(Array.isArray(wa) ? wa : []);
      setNdps(Array.isArray(nd) ? nd : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load pharmacy counter workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['pharmacycounter'], load);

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

  async function createQueue() {
    const ok = await act('/pharmacy-counter/queue', 'queue', {
      patientId: queueForm.patientId || null,
      prescriptionRef: queueForm.prescriptionRef || null,
      priority: queueForm.priority,
    });
    if (ok) {
      setQueueForm(emptyQueueForm);
      setNotice('Queue entry created.');
    }
  }

  async function createItem() {
    const ok = await act('/pharmacy-counter/items', 'item', {
      queueId: itemForm.queueId || null,
      patientId: itemForm.patientId || null,
      drugName: itemForm.drugName,
      dose: itemForm.dose || null,
      quantity: Number(itemForm.quantity),
      batchNo: itemForm.batchNo || null,
      expiryDate: itemForm.expiryDate || null,
      barcode: itemForm.barcode || null,
    });
    if (ok) {
      setItemForm(emptyItemForm);
      setNotice('Dispense item added.');
    }
  }

  async function createFefo() {
    const ok = await act('/pharmacy-counter/fefo', 'fefo', {
      dispenseItemId: fefoForm.dispenseItemId || null,
      batchNo: fefoForm.batchNo,
      expiryDate: fefoForm.expiryDate,
      quantity: Number(fefoForm.quantity),
    });
    if (ok) {
      setFefoForm(emptyFefoForm);
      setNotice('FEFO allocation saved.');
    }
  }

  async function createSubstitution() {
    const ok = await act('/pharmacy-counter/substitutions', 'sub', {
      dispenseItemId: subForm.dispenseItemId || null,
      originalDrug: subForm.originalDrug,
      genericDrug: subForm.genericDrug,
    });
    if (ok) {
      setSubForm(emptySubForm);
      setNotice('Substitution suggested.');
    }
  }

  async function createLabel() {
    const ok = await act('/pharmacy-counter/labels', 'label', {
      queueId: labelForm.queueId || null,
      patientId: labelForm.patientId || null,
      labelText: labelForm.labelText || null,
    });
    if (ok) {
      setLabelForm(emptyLabelForm);
      setNotice('Label queued.');
    }
  }

  async function createBill() {
    const ok = await act('/pharmacy-counter/bills', 'bill', {
      queueId: billForm.queueId || null,
      patientId: billForm.patientId || null,
      amountInr: Number(billForm.amountInr),
      invoiceRef: billForm.invoiceRef || null,
    });
    if (ok) {
      setBillForm(emptyBillForm);
      setNotice('Counter bill created.');
    }
  }

  async function createWardIndent() {
    const ok = await act('/pharmacy-counter/ward-indents', 'ward', {
      ward: wardForm.ward,
      itemName: wardForm.itemName,
      quantity: Number(wardForm.quantity),
    });
    if (ok) {
      setWardForm(emptyWardForm);
      setNotice('Ward indent raised.');
    }
  }

  async function createNdps() {
    const ok = await act('/pharmacy-counter/ndps', 'ndps', {
      patientId: ndpsForm.patientId || null,
      drugName: ndpsForm.drugName,
      quantity: Number(ndpsForm.quantity),
      witnessName: ndpsForm.witnessName || null,
    });
    if (ok) {
      setNdpsForm(emptyNdpsForm);
      setNotice('NDPS dispense recorded.');
    }
  }

  const activeQueue = queue.find((row) => ['CALLED', 'DISPENSING', 'WAITING'].includes(row.status)) ?? null;
  const panelItems = activeQueue ? items.filter((item) => item.queueId === activeQueue.id) : items.slice(0, 5);
  const activeItemIds = new Set(panelItems.map((item) => item.id));
  const panelFefo = fefo
    .filter((row) => row.status === 'ALLOCATED' && (row.dispenseItemId == null || activeItemIds.has(row.dispenseItemId)))
    .sort((a, b) => a.expiryDate.localeCompare(b.expiryDate))
    .slice(0, 3);
  const panelSubstitution =
    substitutions.find((row) => row.status === 'SUGGESTED' && (row.dispenseItemId == null || activeItemIds.has(row.dispenseItemId))) ?? null;
  const panelLabel = activeQueue
    ? labels.find((row) => row.queueId === activeQueue.id)?.labelText ??
      `${activeQueue.prescriptionRef ?? 'Rx'} · ${panelItems.map((item) => item.drugName).join(', ')}`
    : null;
  const panelBill = activeQueue ? bills.find((row) => row.queueId === activeQueue.id && row.status === 'PENDING') ?? null : null;

  function handleScan(code: string) {
    setScanCode(code);
    const match = items.find((item) => item.barcode === code);
    if (match) {
      setNotice(`Scanned ${match.drugName} (${match.batchNo ?? 'no batch'})`);
    } else {
      setNotice(`No dispense item matches barcode ${code}`);
    }
  }

  async function handlePanelPrintLabel() {
    if (!activeQueue) return;
    const ok = await act(
      '/pharmacy-counter/labels',
      'panel-label',
      {
        queueId: activeQueue.id,
        patientId: activeQueue.patientId,
        labelText: panelLabel,
      },
    );
    if (ok) setNotice('Label queued.');
  }

  async function handlePanelBill() {
    if (!panelBill) {
      setNotice('Create a pending bill for this queue in the Bills tab first.');
      return;
    }
    const ok = await act(`/pharmacy-counter/bills/${panelBill.id}/status`, 'panel-bill', { status: 'BILLED' }, 'PATCH');
    if (ok) setNotice('Bill created.');
  }

  const cards = summary
    ? [
        { label: 'Waiting queue', value: String(summary.waitingQueue ?? 0) },
        { label: 'Called', value: String(summary.calledQueue ?? 0) },
        { label: 'Pending items', value: String(summary.pendingItems ?? 0) },
        { label: 'Dispensed items', value: String(summary.dispensedItems ?? 0) },
        { label: 'FEFO allocated', value: String(summary.allocatedFefo ?? 0) },
        { label: 'Substitutions', value: String(summary.suggestedSubstitutions ?? 0) },
        { label: 'Labels queued', value: String(summary.queuedLabels ?? 0) },
        { label: 'Pending bills', value: String(summary.pendingBills ?? 0) },
        { label: 'Ward indents', value: String(summary.requestedWardIndents ?? 0) },
        { label: 'NDPS recorded', value: String(summary.recordedNdps ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Pharmacy Counter Flow')}
        description="Outpatient pharmacy counter: queue, barcode scan, FEFO batches, generic substitution, labels, billing, ward indents and NDPS register."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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
            <TabsTrigger value="queue">Queue</TabsTrigger>
            <TabsTrigger value="items">Items</TabsTrigger>
            <TabsTrigger value="fefo">FEFO</TabsTrigger>
            <TabsTrigger value="substitutions">Substitutions</TabsTrigger>
            <TabsTrigger value="labels">Labels</TabsTrigger>
            <TabsTrigger value="bills">Bills</TabsTrigger>
            <TabsTrigger value="ward-indents">Ward indents</TabsTrigger>
            <TabsTrigger value="ndps">NDPS</TabsTrigger>
          </TabsList>

          <TabsContent value="queue">
            <Stack gap={16}>
              <PharmacyDispensePanel
                queue={activeQueue}
                items={panelItems}
                fefoSuggestions={panelFefo}
                substitution={panelSubstitution}
                labelText={panelLabel}
                billAmount={panelBill ? panelBill.amountInr : null}
                busy={busy}
                onQueueStatus={(status) =>
                  activeQueue ? void act(`/pharmacy-counter/queue/${activeQueue.id}/status`, status === 'CALLED' ? 'panel-call' : status === 'DISPENSING' ? 'panel-dispense' : 'panel-complete', { status }, 'PATCH') : undefined
                }
                onScan={handleScan}
                onConsumeFefo={(id) => void act(`/pharmacy-counter/fefo/${id}/status`, `panel-fefo-${id}`, { status: 'CONSUMED' }, 'PATCH')}
                onSubstitutionDecision={(id, status) => void act(`/pharmacy-counter/substitutions/${id}/status`, `panel-sub-${id}`, { status }, 'PATCH')}
                onPrintLabel={() => void handlePanelPrintLabel()}
                onBill={() => void handlePanelBill()}
              />
              {scanCode ? (
                <ContentPanel>
                  <div style={{ fontSize: 13 }}>
                    {t('Last scanned barcode')}: <strong>{scanCode}</strong>
                  </div>
                </ContentPanel>
              ) : null}

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Prescription</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Queued at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queue.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No patients in the pharmacy queue yet — add the first patient below.</TableCell>
                      </TableRow>
                    ) : null}
                    {queue.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.prescriptionRef ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.queuedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'WAITING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/pharmacy-counter/queue/${row.id}/status`, `queue-${row.id}`, { status: 'CALLED' }, 'PATCH')}
                                >
                                  Call
                                </Button>
                              ) : null}
                              {row.status === 'CALLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/pharmacy-counter/queue/${row.id}/status`, `queue-${row.id}`, { status: 'DISPENSING' }, 'PATCH')}
                                >
                                  Dispense
                                </Button>
                              ) : null}
                              {row.status === 'DISPENSING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/pharmacy-counter/queue/${row.id}/status`, `queue-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add to queue</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Queue patient"
                        value={queueForm.patientId}
                        onChange={(patientId) => setQueueForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Prescription ref" value={queueForm.prescriptionRef} onChange={(e) => setQueueForm({ ...queueForm, prescriptionRef: e.target.value })} />
                      <Select label="Queue priority" value={queueForm.priority} onChange={(e) => setQueueForm({ ...queueForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'queue' || !queueForm.patientId.trim()} onClick={() => void createQueue()}>
                        Add to queue
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Barcode</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {items.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No dispense items yet — add the first item below.</TableCell>
                      </TableRow>
                    ) : null}
                    {items.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.expiryDate ?? '-'}</TableCell>
                        <TableCell>{row.barcode ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `item-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/items/${row.id}/status`, `item-${row.id}`, { status: 'DISPENSED' }, 'PATCH')}
                                  >
                                    Dispense
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `item-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/items/${row.id}/status`, `item-${row.id}`, { status: 'OUT_OF_STOCK' }, 'PATCH')}
                                  >
                                    Out of stock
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scan / add item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item queue ID" value={itemForm.queueId} onChange={(e) => setItemForm({ ...itemForm, queueId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Item patient"
                        value={itemForm.patientId}
                        onChange={(patientId) => setItemForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Drug name" value={itemForm.drugName} onChange={(e) => setItemForm({ ...itemForm, drugName: e.target.value })} />
                      <Input label="Dose" value={itemForm.dose} onChange={(e) => setItemForm({ ...itemForm, dose: e.target.value })} />
                      <Input label="Item quantity" value={itemForm.quantity} onChange={(e) => setItemForm({ ...itemForm, quantity: e.target.value })} />
                      <Input label="Batch no" value={itemForm.batchNo} onChange={(e) => setItemForm({ ...itemForm, batchNo: e.target.value })} />
                      <Input label="Expiry date" type="date" value={itemForm.expiryDate} onChange={(e) => setItemForm({ ...itemForm, expiryDate: e.target.value })} />
                      <Input label="Barcode" value={itemForm.barcode} onChange={(e) => setItemForm({ ...itemForm, barcode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'item' || !itemForm.drugName.trim() || !itemForm.quantity.trim()}
                        onClick={() => void createItem()}
                      >
                        Add dispense item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fefo">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Dispense item</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fefo.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No FEFO allocations yet — allocate the first batch below.</TableCell>
                      </TableRow>
                    ) : null}
                    {fefo.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.dispenseItemId ? row.dispenseItemId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.batchNo}</TableCell>
                        <TableCell>{row.expiryDate}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            {row.status === 'ALLOCATED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `fefo-${row.id}`}
                                onClick={() => void act(`/pharmacy-counter/fefo/${row.id}/status`, `fefo-${row.id}`, { status: 'CONSUMED' }, 'PATCH')}
                              >
                                Consume
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Allocate FEFO batch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="FEFO item ID" value={fefoForm.dispenseItemId} onChange={(e) => setFefoForm({ ...fefoForm, dispenseItemId: e.target.value })} />
                      <Input label="FEFO batch no" value={fefoForm.batchNo} onChange={(e) => setFefoForm({ ...fefoForm, batchNo: e.target.value })} />
                      <Input label="FEFO expiry date" type="date" value={fefoForm.expiryDate} onChange={(e) => setFefoForm({ ...fefoForm, expiryDate: e.target.value })} />
                      <Input label="FEFO quantity" value={fefoForm.quantity} onChange={(e) => setFefoForm({ ...fefoForm, quantity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'fefo' || !fefoForm.batchNo.trim() || !fefoForm.expiryDate || !fefoForm.quantity.trim()}
                        onClick={() => void createFefo()}
                      >
                        Allocate batch
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="substitutions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Original drug</TableHead>
                      <TableHead>Generic drug</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Accepted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {substitutions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No substitution prompts yet — suggest the first generic below.</TableCell>
                      </TableRow>
                    ) : null}
                    {substitutions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.originalDrug}</TableCell>
                        <TableCell>{row.genericDrug}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.acceptedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SUGGESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `sub-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/substitutions/${row.id}/status`, `sub-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `sub-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/substitutions/${row.id}/status`, `sub-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Suggest substitution</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Substitution item ID" value={subForm.dispenseItemId} onChange={(e) => setSubForm({ ...subForm, dispenseItemId: e.target.value })} />
                      <Input label="Original drug" value={subForm.originalDrug} onChange={(e) => setSubForm({ ...subForm, originalDrug: e.target.value })} />
                      <Input label="Generic drug" value={subForm.genericDrug} onChange={(e) => setSubForm({ ...subForm, genericDrug: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'sub' || !subForm.originalDrug.trim() || !subForm.genericDrug.trim()}
                        onClick={() => void createSubstitution()}
                      >
                        Suggest generic
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="labels">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Queue</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Label text</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {labels.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No label print jobs yet — queue the first label below.</TableCell>
                      </TableRow>
                    ) : null}
                    {labels.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.queueId ? row.queueId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.labelText ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `label-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/labels/${row.id}/status`, `label-${row.id}`, { status: 'PRINTED' }, 'PATCH')}
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `label-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/labels/${row.id}/status`, `label-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue label</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Label queue ID" value={labelForm.queueId} onChange={(e) => setLabelForm({ ...labelForm, queueId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Label patient"
                        value={labelForm.patientId}
                        onChange={(patientId) => setLabelForm((f) => ({ ...f, patientId }))}
                      />
                    </div>
                    <Textarea
                      aria-label="Label text"
                      rows={2}
                      value={labelForm.labelText}
                      onChange={(e) => setLabelForm({ ...labelForm, labelText: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'label'} onClick={() => void createLabel()}>
                        Queue label
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bills">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Queue</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Invoice ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Billed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bills.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No counter bills yet — create the first bill below.</TableCell>
                      </TableRow>
                    ) : null}
                    {bills.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.queueId ? row.queueId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.invoiceRef ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.billedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `bill-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/bills/${row.id}/status`, `bill-${row.id}`, { status: 'BILLED' }, 'PATCH')}
                                  >
                                    Bill
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bill-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/bills/${row.id}/status`, `bill-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create counter bill</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Bill queue ID" value={billForm.queueId} onChange={(e) => setBillForm({ ...billForm, queueId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Bill patient"
                        value={billForm.patientId}
                        onChange={(patientId) => setBillForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Bill amount (INR)" value={billForm.amountInr} onChange={(e) => setBillForm({ ...billForm, amountInr: e.target.value })} />
                      <Input label="Invoice ref" value={billForm.invoiceRef} onChange={(e) => setBillForm({ ...billForm, invoiceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'bill' || !billForm.amountInr.trim()} onClick={() => void createBill()}>
                        Create bill
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ward-indents">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Fulfilled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {wardIndents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ward indents yet — raise the first indent below.</TableCell>
                      </TableRow>
                    ) : null}
                    {wardIndents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.fulfilledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ward-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/ward-indents/${row.id}/status`, `ward-${row.id}`, { status: 'FULFILLED' }, 'PATCH')}
                                  >
                                    Fulfil
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ward-${row.id}`}
                                    onClick={() => void act(`/pharmacy-counter/ward-indents/${row.id}/status`, `ward-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="pharmacycounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Raise ward indent</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Ward" value={wardForm.ward} onChange={(e) => setWardForm({ ...wardForm, ward: e.target.value })} />
                      <Input label="Ward item name" value={wardForm.itemName} onChange={(e) => setWardForm({ ...wardForm, itemName: e.target.value })} />
                      <Input label="Ward quantity" value={wardForm.quantity} onChange={(e) => setWardForm({ ...wardForm, quantity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'ward' || !wardForm.ward.trim() || !wardForm.itemName.trim() || !wardForm.quantity.trim()}
                        onClick={() => void createWardIndent()}
                      >
                        Raise indent
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ndps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Witness</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Dispensed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ndps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No NDPS dispense logs yet — record the first dispense below.</TableCell>
                      </TableRow>
                    ) : null}
                    {ndps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.witnessName ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.dispensedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="pharmacycounter:manage:ndps">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `ndps-${row.id}`}
                                onClick={() => void act(`/pharmacy-counter/ndps/${row.id}/status`, `ndps-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                              >
                                Verify
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="pharmacycounter:manage:ndps">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record NDPS dispense</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="NDPS patient"
                        value={ndpsForm.patientId}
                        onChange={(patientId) => setNdpsForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="NDPS drug name" value={ndpsForm.drugName} onChange={(e) => setNdpsForm({ ...ndpsForm, drugName: e.target.value })} />
                      <Input label="NDPS quantity" value={ndpsForm.quantity} onChange={(e) => setNdpsForm({ ...ndpsForm, quantity: e.target.value })} />
                      <Input label="Witness name" value={ndpsForm.witnessName} onChange={(e) => setNdpsForm({ ...ndpsForm, witnessName: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'ndps' || !ndpsForm.drugName.trim() || !ndpsForm.quantity.trim()} onClick={() => void createNdps()}>
                        Record NDPS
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
