'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
  t,
} from '@squamed/ui';
import type { BadgeVariant, StatusTone } from '@squamed/ui';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { ProcurementDepthPanel } from './ProcurementDepthPanel';
import { ProcurementIndiaPanel } from './ProcurementIndiaPanel';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface RequisitionLine {
  itemCode: string;
  itemName: string;
  quantity: number;
  unitPriceInr: number;
  drugId: string | null;
}

interface Requisition {
  id: string;
  number: string;
  department: string;
  status: string;
  notes: string | null;
  lines: RequisitionLine[];
  totalInr: number;
}

interface PurchaseOrder {
  id: string;
  number: string;
  requisitionId: string;
  vendorId: string | null;
  vendorName: string | null;
  status: string;
  totalInr: number;
  issuedAt: string | null;
  lines: RequisitionLine[];
}

interface ReceiptLine {
  itemCode: string;
  itemName: string | null;
  quantity: number;
  drugId: string | null;
  batchNumber: string | null;
  expiryDate: string | null;
  unitPrice: number | null;
}

interface GoodsReceipt {
  id: string;
  number: string;
  poId: string;
  poNumber: string | null;
  notes: string | null;
  receivedAt: string | null;
  lines: ReceiptLine[];
}

interface Vendor {
  id: string;
  code: string;
  name: string;
  contactPerson: string | null;
  phone: string | null;
  email: string | null;
  taxId: string | null;
  isActive: boolean;
}

interface VendorPayment {
  id: string;
  vendorId: string;
  vendorName: string | null;
  poId: string | null;
  amountInr: number;
  method: string;
  reference: string | null;
  paidAt: string | null;
  notes: string | null;
}

interface StockRow {
  itemCode: string;
  itemName: string;
  quantityOnHand: number;
  reorderLevel: number;
}

interface DrugOption {
  id: string;
  code: string;
  name: string;
}

interface Notice {
  tone: StatusTone;
  label: string;
}

const TABS = ['Requisitions', 'Purchase orders', 'Goods receipts', 'Vendors', 'Vendor payments', 'Stock', 'Invoices', 'GST / ITC', 'Scorecards', 'Rate contracts', 'Tenders', 'Stock transfers', 'Bin stock', 'Vendor portal', 'Barcode / RFID', 'Analytics'];
const DEPTH_TABS = new Set(['Invoices', 'Scorecards', 'Rate contracts', 'Tenders', 'Stock transfers', 'Barcode / RFID', 'Analytics']);
const INDIA_TABS = new Set(['GST / ITC', 'Bin stock', 'Vendor portal']);

const statusVariants: Record<string, BadgeVariant> = {
  DRAFT: 'neutral',
  SUBMITTED: 'information',
  APPROVED: 'success',
  REJECTED: 'critical',
  CANCELLED: 'critical',
  ORDERED: 'information',
  ISSUED: 'warning',
  RECEIVED: 'success',
};

function label(value: string | null | undefined): string {
  if (!value) return '-';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : formatIndianDateTime(date);
}

interface RequisitionDraftLine {
  itemCode: string;
  itemName: string;
  quantity: string;
  unitPriceInr: string;
  drugId: string;
}

interface ReceiptDraftLine {
  itemCode: string;
  itemName: string;
  quantity: string;
  drugId: string;
  batchNumber: string;
  expiryDate: string;
  unitPrice: string;
  schedule: string;
}

export function ProcurementWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Requisitions');
  const [requisitions, setRequisitions] = useState<Requisition[]>([]);
  const [orders, setOrders] = useState<PurchaseOrder[]>([]);
  const [receipts, setReceipts] = useState<GoodsReceipt[]>([]);
  const [vendors, setVendors] = useState<Vendor[]>([]);
  const [payments, setPayments] = useState<VendorPayment[]>([]);
  const [stock, setStock] = useState<StockRow[]>([]);
  const [drugs, setDrugs] = useState<DrugOption[]>([]);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [reqs, pos, grns, vends, pays, stocks] = await Promise.all([
        tracked(failures, apiFetch<Requisition[]>('/ops/procurement/requisitions'), [] as Requisition[]),
        tracked(failures, apiFetch<PurchaseOrder[]>('/ops/procurement/orders'), [] as PurchaseOrder[]),
        tracked(failures, apiFetch<GoodsReceipt[]>('/ops/procurement/receipts'), [] as GoodsReceipt[]),
        tracked(failures, apiFetch<Vendor[]>('/ops/procurement/vendors'), [] as Vendor[]),
        tracked(failures, apiFetch<VendorPayment[]>('/ops/procurement/vendor-payments'), [] as VendorPayment[]),
        tracked(failures, apiFetch<StockRow[]>('/ops/procurement/stock'), [] as StockRow[]),
      ]);
      setRequisitions(reqs ?? []);
      setOrders(pos ?? []);
      setReceipts(grns ?? []);
      setVendors(vends ?? []);
      setPayments(pays ?? []);
      setStock(stocks ?? []);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load procurement data');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    void apiFetch<DrugOption[]>('/master-data/drugs?size=200&active=true')
      .then((rows) => setDrugs(rows ?? []))
      .catch(() => setDrugs([]));
  }, [apiFetch]);

  useRealtimeRefresh(['ops'], load);

  async function post(path: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice({ tone: 'success', label: done });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  const [reqOpen, setReqOpen] = useState(false);
  const [reqError, setReqError] = useState<string | null>(null);
  const [reqDepartment, setReqDepartment] = useState('');
  const [reqNotes, setReqNotes] = useState('');
  const [reqLines, setReqLines] = useState<RequisitionDraftLine[]>([
    { itemCode: '', itemName: '', quantity: '1', unitPriceInr: '0', drugId: '' },
  ]);

  function resetReq() {
    setReqDepartment('');
    setReqNotes('');
    setReqLines([{ itemCode: '', itemName: '', quantity: '1', unitPriceInr: '0', drugId: '' }]);
    setReqError(null);
  }

  async function createRequisition() {
    setReqError(null);
    if (!reqDepartment.trim()) {
      setReqError('Department is required.');
      return;
    }
    const lines = reqLines
      .filter((line) => line.itemCode.trim() !== '' && line.itemName.trim() !== '')
      .map((line) => ({
        itemCode: line.itemCode.trim(),
        itemName: line.itemName.trim(),
        quantity: Number(line.quantity),
        unitPriceInr: Number(line.unitPriceInr || '0'),
        drugId: line.drugId || undefined,
      }));
    if (lines.length === 0 || lines.some((line) => !line.quantity || line.quantity <= 0)) {
      setReqError('Add at least one line with a valid quantity.');
      return;
    }
    setBusy('create-req');
    setError(null);
    try {
      await apiFetch('/ops/procurement/requisitions', {
        method: 'POST',
        body: JSON.stringify({ department: reqDepartment.trim(), notes: reqNotes.trim() || undefined, lines }),
      });
      setReqOpen(false);
      resetReq();
      setNotice({ tone: 'success', label: 'Requisition created' });
      await load();
    } catch (e) {
      setReqError(e instanceof Error ? e.message : 'Failed to create requisition');
    } finally {
      setBusy(null);
    }
  }

  const [orderReq, setOrderReq] = useState<Requisition | null>(null);
  const [orderVendorId, setOrderVendorId] = useState('');
  const [orderError, setOrderError] = useState<string | null>(null);

  async function createOrder() {
    if (!orderReq) return;
    setOrderError(null);
    setBusy(`order-${orderReq.id}`);
    try {
      await apiFetch(`/ops/procurement/requisitions/${orderReq.id}/order`, {
        method: 'POST',
        body: JSON.stringify({ vendorId: orderVendorId || undefined }),
      });
      setOrderReq(null);
      setOrderVendorId('');
      setNotice({ tone: 'success', label: 'Purchase order issued' });
      await load();
    } catch (e) {
      setOrderError(e instanceof Error ? e.message : 'Failed to create purchase order');
    } finally {
      setBusy(null);
    }
  }

  const [receiptOrder, setReceiptOrder] = useState<PurchaseOrder | null>(null);
  const [receiptNotes, setReceiptNotes] = useState('');
  const [receiptLines, setReceiptLines] = useState<ReceiptDraftLine[]>([]);
  const [receiptError, setReceiptError] = useState<string | null>(null);

  function openReceipt(order: PurchaseOrder) {
    setReceiptOrder(order);
    setReceiptNotes('');
    setReceiptError(null);
    setReceiptLines(
      order.lines.map((line) => ({
        itemCode: line.itemCode,
        itemName: line.itemName,
        quantity: String(line.quantity),
        drugId: line.drugId ?? '',
        batchNumber: '',
        expiryDate: '',
        unitPrice: String(line.unitPriceInr ?? 0),
        schedule: 'OTC',
      })),
    );
  }

  async function submitReceipt() {
    if (!receiptOrder) return;
    setReceiptError(null);
    const lines = receiptLines
      .filter((line) => Number(line.quantity) > 0)
      .map((line) => ({
        itemCode: line.itemCode,
        quantity: Number(line.quantity),
        drugId: line.drugId || undefined,
        batchNumber: line.batchNumber.trim() || undefined,
        expiryDate: line.expiryDate || undefined,
        unitPrice: line.unitPrice.trim() === '' ? undefined : Number(line.unitPrice),
        schedule: line.drugId ? line.schedule : undefined,
      }));
    if (lines.length === 0) {
      setReceiptError('Enter a received quantity for at least one line.');
      return;
    }
    setBusy('receipt');
    try {
      await apiFetch(`/ops/procurement/orders/${receiptOrder.id}/receive`, {
        method: 'POST',
        body: JSON.stringify({ lines, notes: receiptNotes.trim() || undefined }),
      });
      setReceiptOrder(null);
      setNotice({ tone: 'success', label: 'Goods receipt recorded' });
      await load();
    } catch (e) {
      setReceiptError(e instanceof Error ? e.message : 'Failed to record goods receipt');
    } finally {
      setBusy(null);
    }
  }

  const [vendorOpen, setVendorOpen] = useState(false);
  const [vendorError, setVendorError] = useState<string | null>(null);
  const [vendorForm, setVendorForm] = useState({
    code: '',
    name: '',
    contactPerson: '',
    phone: '',
    email: '',
    taxId: '',
  });

  async function createVendor() {
    setVendorError(null);
    if (!vendorForm.code.trim() || !vendorForm.name.trim()) {
      setVendorError('Vendor code and name are required.');
      return;
    }
    setBusy('vendor');
    try {
      await apiFetch('/ops/procurement/vendors', {
        method: 'POST',
        body: JSON.stringify({
          code: vendorForm.code.trim(),
          name: vendorForm.name.trim(),
          contactPerson: vendorForm.contactPerson.trim() || undefined,
          phone: vendorForm.phone.trim() || undefined,
          email: vendorForm.email.trim() || undefined,
          taxId: vendorForm.taxId.trim() || undefined,
        }),
      });
      setVendorOpen(false);
      setVendorForm({ code: '', name: '', contactPerson: '', phone: '', email: '', taxId: '' });
      setNotice({ tone: 'success', label: 'Vendor saved' });
      await load();
    } catch (e) {
      setVendorError(e instanceof Error ? e.message : 'Failed to save vendor');
    } finally {
      setBusy(null);
    }
  }

  async function toggleVendor(vendor: Vendor) {
    setBusy(`vendor-${vendor.id}`);
    setError(null);
    try {
      await apiFetch(`/ops/procurement/vendors/${vendor.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          code: vendor.code,
          name: vendor.name,
          contactPerson: vendor.contactPerson ?? undefined,
          phone: vendor.phone ?? undefined,
          email: vendor.email ?? undefined,
          taxId: vendor.taxId ?? undefined,
          isActive: !vendor.isActive,
        }),
      });
      setNotice({ tone: 'success', label: vendor.isActive ? 'Vendor deactivated' : 'Vendor activated' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update vendor');
    } finally {
      setBusy(null);
    }
  }

  const [payOpen, setPayOpen] = useState(false);
  const [payError, setPayError] = useState<string | null>(null);
  const [payForm, setPayForm] = useState({
    vendorId: '',
    poId: '',
    amountInr: '',
    method: 'BANK_TRANSFER',
    reference: '',
    notes: '',
  });

  async function createPayment() {
    setPayError(null);
    if (!payForm.vendorId) {
      setPayError('Select a vendor.');
      return;
    }
    const amount = Number(payForm.amountInr);
    if (!amount || amount <= 0) {
      setPayError('Enter a valid payment amount.');
      return;
    }
    setBusy('payment');
    try {
      await apiFetch('/ops/procurement/vendor-payments', {
        method: 'POST',
        body: JSON.stringify({
          vendorId: payForm.vendorId,
          poId: payForm.poId || undefined,
          amountInr: amount,
          method: payForm.method,
          reference: payForm.reference.trim() || undefined,
          notes: payForm.notes.trim() || undefined,
        }),
      });
      setPayOpen(false);
      setPayForm({ vendorId: '', poId: '', amountInr: '', method: 'BANK_TRANSFER', reference: '', notes: '' });
      setNotice({ tone: 'success', label: 'Vendor payment recorded' });
      await load();
    } catch (e) {
      setPayError(e instanceof Error ? e.message : 'Failed to record payment');
    } finally {
      setBusy(null);
    }
  }

  async function transitionRequisition(req: Requisition, status: string) {
    await post(`/ops/procurement/requisitions/${req.id}/status`, { status }, `req-${req.id}-${status}`, `Requisition ${label(status)}`);
  }

  if (loading && requisitions.length === 0 && orders.length === 0 && vendors.length === 0 && stock.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Procurement')}
        description="Vendors, purchase requisitions, purchase orders, goods receipt and vendor payments."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="ops:write:procurement">
              <Button size="sm" onClick={() => setReqOpen(true)}>
                New requisition
              </Button>
            </Can>
          </div>
        }
      />

      {notice ? <StatusIndicator tone={notice.tone} label={notice.label} /> : null}
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}

      <div style={{ height: 16 }} />

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {DEPTH_TABS.has(tab) ? <ProcurementDepthPanel apiFetch={apiFetch} tab={tab} /> : null}
      {INDIA_TABS.has(tab) ? <ProcurementIndiaPanel apiFetch={apiFetch} tab={tab} /> : null}

      {tab === 'Requisitions' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Number</TableHead>
                <TableHead>{t('Department')}</TableHead>
                <TableHead>{t('Items')}</TableHead>
                <TableHead>{t('Total (INR)')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {requisitions.length === 0 ? (
                <TableRow>
                  <TableCell>No purchase requisitions.</TableCell>
                </TableRow>
              ) : (
                requisitions.map((req) => (
                  <TableRow key={req.id}>
                    <TableCell>
                      <strong>{req.number}</strong>
                    </TableCell>
                    <TableCell>{req.department}</TableCell>
                    <TableCell>
                      {req.lines.map((line) => `${line.itemName} x${line.quantity}`).join(', ') || '-'}
                    </TableCell>
                    <TableCell>{formatInr(req.totalInr)}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[req.status] ?? 'neutral'}>{label(req.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="ops:write:procurement">
                        <Stack direction="row" gap={6} wrap>
                          {req.status === 'DRAFT' ? (
                            <Button size="sm" loading={busy === `req-${req.id}-SUBMITTED`} onClick={() => void transitionRequisition(req, 'SUBMITTED')}>
                              {t('Submit')}
                            </Button>
                          ) : null}
                          {req.status === 'SUBMITTED' ? (
                            <>
                              <Button size="sm" loading={busy === `req-${req.id}-APPROVED`} onClick={() => void transitionRequisition(req, 'APPROVED')}>
                                {t('Approve')}
                              </Button>
                              <Button size="sm" variant="outline" loading={busy === `req-${req.id}-REJECTED`} onClick={() => void transitionRequisition(req, 'REJECTED')}>
                                {t('Reject')}
                              </Button>
                            </>
                          ) : null}
                          {req.status === 'APPROVED' ? (
                            <Button
                              size="sm"
                              onClick={() => {
                                setOrderReq(req);
                                setOrderVendorId('');
                                setOrderError(null);
                              }}
                            >
                              Create PO
                            </Button>
                          ) : null}
                          {req.status === 'DRAFT' || req.status === 'SUBMITTED' ? (
                            <Button size="sm" variant="ghost" loading={busy === `req-${req.id}-CANCELLED`} onClick={() => void transitionRequisition(req, 'CANCELLED')}>
                              {t('Cancel')}
                            </Button>
                          ) : null}
                        </Stack>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Purchase orders' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('PO number')}</TableHead>
                <TableHead>{t('Vendor')}</TableHead>
                <TableHead>{t('Items')}</TableHead>
                <TableHead>{t('Total (INR)')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Issued')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {orders.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No purchase orders.')}</TableCell>
                </TableRow>
              ) : (
                orders.map((order) => (
                  <TableRow key={order.id}>
                    <TableCell>
                      <strong>{order.number}</strong>
                    </TableCell>
                    <TableCell>{order.vendorName ?? 'Unassigned'}</TableCell>
                    <TableCell>{order.lines.map((line) => `${line.itemName} x${line.quantity}`).join(', ') || '-'}</TableCell>
                    <TableCell>{formatInr(order.totalInr)}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[order.status] ?? 'neutral'}>{label(order.status)}</Badge>
                    </TableCell>
                    <TableCell>{formatDate(order.issuedAt)}</TableCell>
                    <TableCell>
                      <Stack direction="row" gap={6} wrap>
                        {order.status === 'ISSUED' ? (
                          <Can anyOf="ops:write:procurement">
                            <Button size="sm" onClick={() => openReceipt(order)}>
                              {t('Receive GRN')}
                            </Button>
                          </Can>
                        ) : null}
                        <a href={`/procurement/print/po/${order.id}`} target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
                          Print PO
                        </a>
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Goods receipts' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>GRN number</TableHead>
                <TableHead>PO</TableHead>
                <TableHead>{t('Lines')}</TableHead>
                <TableHead>{t('Notes')}</TableHead>
                <TableHead>{t('Received')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {receipts.length === 0 ? (
                <TableRow>
                  <TableCell>No goods receipts.</TableCell>
                </TableRow>
              ) : (
                receipts.map((receipt) => (
                  <TableRow key={receipt.id}>
                    <TableCell>
                      <strong>{receipt.number}</strong>
                    </TableCell>
                    <TableCell>{receipt.poNumber ?? '-'}</TableCell>
                    <TableCell>
                      {receipt.lines
                        .map((line) => `${line.itemName ?? line.itemCode} x${line.quantity}${line.batchNumber ? ` (batch ${line.batchNumber})` : ''}`)
                        .join(', ')}
                    </TableCell>
                    <TableCell>{receipt.notes ?? '-'}</TableCell>
                    <TableCell>{formatDate(receipt.receivedAt)}</TableCell>
                    <TableCell>
                      <a href={`/procurement/print/grn/${receipt.id}`} target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
                        Print GRN
                      </a>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Vendors' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setVendorOpen(true)}>
                {t('Add vendor')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>Contact</TableHead>
                  <TableHead>{t('Phone')}</TableHead>
                  <TableHead>Tax ID</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {vendors.length === 0 ? (
                  <TableRow>
                    <TableCell>No vendors registered.</TableCell>
                  </TableRow>
                ) : (
                  vendors.map((vendor) => (
                    <TableRow key={vendor.id}>
                      <TableCell>{vendor.code}</TableCell>
                      <TableCell>
                        <strong>{vendor.name}</strong>
                      </TableCell>
                      <TableCell>{vendor.contactPerson ?? '-'}</TableCell>
                      <TableCell>{vendor.phone ?? '-'}</TableCell>
                      <TableCell>{vendor.taxId ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={vendor.isActive ? 'success' : 'neutral'}>{vendor.isActive ? 'Active' : 'Inactive'}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="ops:write:procurement">
                          <Button size="sm" variant="outline" loading={busy === `vendor-${vendor.id}`} onClick={() => void toggleVendor(vendor)}>
                            {vendor.isActive ? 'Deactivate' : 'Activate'}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Vendor payments' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setPayOpen(true)}>
                {t('Record payment')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Vendor')}</TableHead>
                  <TableHead>PO</TableHead>
                  <TableHead>{t('Amount (INR)')}</TableHead>
                  <TableHead>{t('Method')}</TableHead>
                  <TableHead>{t('Reference')}</TableHead>
                  <TableHead>{t('Paid')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {payments.length === 0 ? (
                  <TableRow>
                    <TableCell>No vendor payments recorded.</TableCell>
                  </TableRow>
                ) : (
                  payments.map((payment) => (
                    <TableRow key={payment.id}>
                      <TableCell>{payment.vendorName ?? '-'}</TableCell>
                      <TableCell>{orders.find((order) => order.id === payment.poId)?.number ?? '-'}</TableCell>
                      <TableCell>{formatInr(payment.amountInr)}</TableCell>
                      <TableCell>{label(payment.method)}</TableCell>
                      <TableCell>{payment.reference ?? '-'}</TableCell>
                      <TableCell>{formatDate(payment.paidAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Stock' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Item code')}</TableHead>
                <TableHead>{t('Item name')}</TableHead>
                <TableHead>On hand</TableHead>
                <TableHead>{t('Reorder level')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stock.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No stock items.')}</TableCell>
                </TableRow>
              ) : (
                stock.map((item) => (
                  <TableRow key={item.itemCode}>
                    <TableCell>{item.itemCode}</TableCell>
                    <TableCell>
                      <strong>{item.itemName}</strong>
                    </TableCell>
                    <TableCell>
                      {item.quantityOnHand}{' '}
                      {item.quantityOnHand <= item.reorderLevel ? (
                        <Badge variant="critical" size="sm">
                          {t('Low')}
                        </Badge>
                      ) : null}
                    </TableCell>
                    <TableCell>{item.reorderLevel}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      <Modal
        open={reqOpen}
        onClose={() => setReqOpen(false)}
        title="New purchase requisition"
        description="Request items from a department. Optionally link a line to a pharmacy drug."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setReqOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'create-req'} onClick={() => void createRequisition()}>
              Create requisition
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {reqError ? <StatusIndicator tone="critical" label={reqError} /> : null}
          <Input label={t('Department')} value={reqDepartment} onChange={(e) => setReqDepartment(e.target.value)} />
          <Input label={t('Notes')} value={reqNotes} onChange={(e) => setReqNotes(e.target.value)} />
          <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>LINES</div>
          {reqLines.map((line, index) => (
            <Stack key={index} gap={6} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <Stack direction="row" gap={8} wrap>
                <div style={{ flex: 1, minWidth: 120 }}>
                  <Input
                    label={t('Item code')}
                    value={line.itemCode}
                    onChange={(e) => {
                      const next = [...reqLines];
                      next[index] = { ...next[index], itemCode: e.target.value };
                      setReqLines(next);
                    }}
                  />
                </div>
                <div style={{ flex: 2, minWidth: 160 }}>
                  <Input
                    label={t('Item name')}
                    value={line.itemName}
                    onChange={(e) => {
                      const next = [...reqLines];
                      next[index] = { ...next[index], itemName: e.target.value };
                      setReqLines(next);
                    }}
                  />
                </div>
              </Stack>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 100 }}>
                  <Input
                    label={t('Quantity')}
                    type="number"
                    value={line.quantity}
                    onChange={(e) => {
                      const next = [...reqLines];
                      next[index] = { ...next[index], quantity: e.target.value };
                      setReqLines(next);
                    }}
                  />
                </div>
                <div style={{ width: 130 }}>
                  <Input
                    label={t('Unit price (INR)')}
                    type="number"
                    value={line.unitPriceInr}
                    onChange={(e) => {
                      const next = [...reqLines];
                      next[index] = { ...next[index], unitPriceInr: e.target.value };
                      setReqLines(next);
                    }}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 180 }}>
                  <Select
                    label="Pharmacy drug (optional)"
                    value={line.drugId}
                    onChange={(e) => {
                      const next = [...reqLines];
                      const drugId = e.target.value;
                      const drug = drugs.find((d) => d.id === drugId);
                      next[index] = {
                        ...next[index],
                        drugId,
                        itemCode: drug && next[index].itemCode.trim() === '' ? drug.code : next[index].itemCode,
                        itemName: drug && next[index].itemName.trim() === '' ? drug.name : next[index].itemName,
                      };
                      setReqLines(next);
                    }}
                  >
                    <option value="">{t('Not a pharmacy item')}</option>
                    {drugs.map((drug) => (
                      <option key={drug.id} value={drug.id}>
                        {drug.name} ({drug.code})
                      </option>
                    ))}
                  </Select>
                </div>
                {reqLines.length > 1 ? (
                  <Button variant="ghost" size="sm" onClick={() => setReqLines(reqLines.filter((_, i) => i !== index))}>
                    {t('Remove')}
                  </Button>
                ) : null}
              </Stack>
            </Stack>
          ))}
          <Button
            variant="outline"
            size="sm"
            onClick={() => setReqLines([...reqLines, { itemCode: '', itemName: '', quantity: '1', unitPriceInr: '0', drugId: '' }])}
          >
            {t('Add line')}
          </Button>
        </Stack>
      </Modal>

      <Modal
        open={orderReq !== null}
        onClose={() => setOrderReq(null)}
        title={orderReq ? `Create purchase order for ${orderReq.number}` : 'Create purchase order'}
        footer={
          <>
            <Button variant="outline" onClick={() => setOrderReq(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === `order-${orderReq?.id}`} onClick={() => void createOrder()}>
              Issue PO
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {orderError ? <StatusIndicator tone="critical" label={orderError} /> : null}
          <Select label={t('Vendor')} value={orderVendorId} onChange={(e) => setOrderVendorId(e.target.value)}>
            <option value="">Select vendor (optional)</option>
            {vendors
              .filter((vendor) => vendor.isActive)
              .map((vendor) => (
                <option key={vendor.id} value={vendor.id}>
                  {vendor.name} ({vendor.code})
                </option>
              ))}
          </Select>
        </Stack>
      </Modal>

      <Modal
        open={receiptOrder !== null}
        onClose={() => setReceiptOrder(null)}
        title={receiptOrder ? `Goods receipt for ${receiptOrder.number}` : 'Goods receipt'}
        description="Received quantities update procurement stock. Lines linked to a pharmacy drug also add a pharmacy stock batch."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setReceiptOrder(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'receipt'} onClick={() => void submitReceipt()}>
              Record receipt
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {receiptError ? <StatusIndicator tone="critical" label={receiptError} /> : null}
          <Input label={t('Notes')} value={receiptNotes} onChange={(e) => setReceiptNotes(e.target.value)} />
          {receiptLines.map((line, index) => (
            <Stack key={`${line.itemCode}-${index}`} gap={6} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>{line.itemName || line.itemCode}</div>
              <Stack direction="row" gap={8} wrap>
                <div style={{ width: 110 }}>
                  <Input
                    label={t('Received qty')}
                    type="number"
                    value={line.quantity}
                    onChange={(e) => {
                      const next = [...receiptLines];
                      next[index] = { ...next[index], quantity: e.target.value };
                      setReceiptLines(next);
                    }}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 170 }}>
                  <Select
                    label="Pharmacy drug"
                    value={line.drugId}
                    onChange={(e) => {
                      const next = [...receiptLines];
                      next[index] = { ...next[index], drugId: e.target.value };
                      setReceiptLines(next);
                    }}
                  >
                    <option value="">{t('Not a pharmacy item')}</option>
                    {drugs.map((drug) => (
                      <option key={drug.id} value={drug.id}>
                        {drug.name} ({drug.code})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 130 }}>
                  <Input
                    label={t('Batch number')}
                    value={line.batchNumber}
                    onChange={(e) => {
                      const next = [...receiptLines];
                      next[index] = { ...next[index], batchNumber: e.target.value };
                      setReceiptLines(next);
                    }}
                  />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label={t('Expiry date')}
                    type="date"
                    value={line.expiryDate}
                    onChange={(e) => {
                      const next = [...receiptLines];
                      next[index] = { ...next[index], expiryDate: e.target.value };
                      setReceiptLines(next);
                    }}
                  />
                </div>
                <div style={{ width: 120 }}>
                  <Select
                    label={t('Schedule')}
                    value={line.schedule}
                    onChange={(e) => {
                      const next = [...receiptLines];
                      next[index] = { ...next[index], schedule: e.target.value };
                      setReceiptLines(next);
                    }}
                  >
                    {['OTC', 'H', 'H1', 'X'].map((value) => (
                      <option key={value} value={value}>
                        {value}
                      </option>
                    ))}
                  </Select>
                </div>
              </Stack>
            </Stack>
          ))}
        </Stack>
      </Modal>

      <Modal
        open={vendorOpen}
        onClose={() => setVendorOpen(false)}
        title={t('Add vendor')}
        footer={
          <>
            <Button variant="outline" onClick={() => setVendorOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'vendor'} onClick={() => void createVendor()}>
              Save vendor
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {vendorError ? <StatusIndicator tone="critical" label={vendorError} /> : null}
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Code')} value={vendorForm.code} onChange={(e) => setVendorForm({ ...vendorForm, code: e.target.value })} />
            </div>
            <div style={{ flex: 2 }}>
              <Input label={t('Name')} value={vendorForm.name} onChange={(e) => setVendorForm({ ...vendorForm, name: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label="Contact person"
                value={vendorForm.contactPerson}
                onChange={(e) => setVendorForm({ ...vendorForm, contactPerson: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Phone')} value={vendorForm.phone} onChange={(e) => setVendorForm({ ...vendorForm, phone: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Email')} value={vendorForm.email} onChange={(e) => setVendorForm({ ...vendorForm, email: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label="Tax ID" value={vendorForm.taxId} onChange={(e) => setVendorForm({ ...vendorForm, taxId: e.target.value })} />
            </div>
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={payOpen}
        onClose={() => setPayOpen(false)}
        title="Record vendor payment"
        footer={
          <>
            <Button variant="outline" onClick={() => setPayOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'payment'} onClick={() => void createPayment()}>
              Save payment
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {payError ? <StatusIndicator tone="critical" label={payError} /> : null}
          <Select label={t('Vendor')} value={payForm.vendorId} onChange={(e) => setPayForm({ ...payForm, vendorId: e.target.value })}>
            <option value="">Select vendor</option>
            {vendors.map((vendor) => (
              <option key={vendor.id} value={vendor.id}>
                {vendor.name} ({vendor.code})
              </option>
            ))}
          </Select>
          <Select label="Purchase order (optional)" value={payForm.poId} onChange={(e) => setPayForm({ ...payForm, poId: e.target.value })}>
            <option value="">No linked PO</option>
            {orders.map((order) => (
              <option key={order.id} value={order.id}>
                {order.number} - {order.vendorName ?? 'Unassigned'}
              </option>
            ))}
          </Select>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Amount (INR)')}
                type="number"
                value={payForm.amountInr}
                onChange={(e) => setPayForm({ ...payForm, amountInr: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Select label={t('Method')} value={payForm.method} onChange={(e) => setPayForm({ ...payForm, method: e.target.value })}>
                {['BANK_TRANSFER', 'CHEQUE', 'CASH', 'UPI'].map((method) => (
                  <option key={method} value={method}>
                    {label(method)}
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          <Input label={t('Reference')} value={payForm.reference} onChange={(e) => setPayForm({ ...payForm, reference: e.target.value })} />
          <Input label={t('Notes')} value={payForm.notes} onChange={(e) => setPayForm({ ...payForm, notes: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
