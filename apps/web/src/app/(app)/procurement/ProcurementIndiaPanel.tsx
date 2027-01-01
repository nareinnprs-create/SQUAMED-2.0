'use client';

import { useCallback, useEffect, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';
import { statusLabel } from '@/lib/labels';

function can(permissions: readonly string[] | undefined, required: string): boolean {
  if (!permissions || permissions.length === 0) return true;
  const req = required.split(':');
  return permissions.some((granted) => {
    const parts = granted.split(':');
    if (parts.length < 2 || req.length < 2) return granted === required;
    if (parts[0] !== '*' && parts[0] !== req[0]) return false;
    if (parts[1] !== '*' && parts[1] !== req[1]) return false;
    if (parts.length > 2 && req.length > 2 && parts[2] !== '*' && parts[2] !== req[2]) return false;
    return true;
  });
}
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { formatInr } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function ProcurementIndiaPanel({ apiFetch, tab }: { apiFetch: ApiFetch; tab: string }) {
  const auth = useOptionalAuth();
  const canVendorPortal = can(auth?.user?.permissions, 'ops:manage:vendor_portal');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [vendors, setVendors] = useState<Row[]>([]);
  const [orders, setOrders] = useState<Row[]>([]);
  const [receipts, setReceipts] = useState<Row[]>([]);
  const [invoices, setInvoices] = useState<Row[]>([]);
  const [itc, setItc] = useState<Row[]>([]);
  const [access, setAccess] = useState<Row[]>([]);
  const [tenders, setTenders] = useState<Row[]>([]);
  const [binStock, setBinStock] = useState<Row[]>([]);
  const [portalToken, setPortalToken] = useState('');
  const [portalSummary, setPortalSummary] = useState<Row | null>(null);

  const [invoiceForm, setInvoiceForm] = useState({
    vendorId: '',
    poId: '',
    grnId: '',
    invoiceNumber: '',
    invoiceDate: '',
    supplierGstin: '',
    placeOfSupply: '',
    invoiceType: 'GST',
    subtotal: '',
    cgstAmount: '',
    sgstAmount: '',
    igstAmount: '',
    cessAmount: '',
    tdsAmount: '',
    totalAmount: '',
    creditDays: '30',
    itcEligible: true,
    reverseCharge: false,
    notes: '',
  });
  const [invoiceLines, setInvoiceLines] = useState<Array<{ itemCode: string; itemName: string; hsnCode: string; quantity: string; unitPrice: string; gstRate: string }>>([
    { itemCode: '', itemName: '', hsnCode: '', quantity: '1', unitPrice: '', gstRate: '5' },
  ]);
  const [claimForm, setClaimForm] = useState<{ id: string | null; period: string; reason: string }>({ id: null, period: '', reason: '' });
  const [accessForm, setAccessForm] = useState({ vendorId: '', contactEmail: '', notes: '' });
  const [portalInvoiceForm, setPortalInvoiceForm] = useState({
    invoiceNumber: '',
    invoiceDate: '',
    subtotal: '',
    taxAmount: '',
    totalAmount: '',
    supplierGstin: '',
    poId: '',
    grnId: '',
    notes: '',
  });
  const [portalBidForm, setPortalBidForm] = useState({ tenderId: '', bidAmount: '', notes: '' });

  const load = useCallback(async () => {
    try {
      const [v, po, grn] = await Promise.all([
        apiFetch<Row[]>('/ops/procurement/vendors').catch(() => []),
        apiFetch<Row[]>('/ops/procurement/orders').catch(() => []),
        apiFetch<Row[]>('/ops/procurement/receipts').catch(() => []),
      ]);
      setVendors(asArray(v));
      setOrders(asArray(po));
      setReceipts(asArray(grn));
      if (tab === 'GST / ITC') {
        const [inv, it] = await Promise.all([
          apiFetch<Row[]>('/ops/procurement/invoices'),
          apiFetch<Row[]>('/ops/procurement/gst/itc').catch(() => []),
        ]);
        setInvoices(asArray(inv));
        setItc(asArray(it));
      }
      if (tab === 'Vendor portal' && canVendorPortal) {
        const [ac, tn] = await Promise.all([
          apiFetch<Row[]>('/ops/procurement/vendor-portal/access'),
          apiFetch<Row[]>('/ops/procurement/tenders').catch(() => []),
        ]);
        setAccess(asArray(ac));
        setTenders(asArray(tn));
      }
      if (tab === 'Bin stock') {
        setBinStock(asArray(await apiFetch<Row[]>('/ops/procurement/bin-stock')));
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load procurement data');
    }
  }, [apiFetch, tab, canVendorPortal]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  async function createGstInvoice() {
    const lines = invoiceLines
      .filter((l) => l.itemCode.trim() && Number(l.quantity) > 0)
      .map((l) => ({
        itemCode: l.itemCode.trim(),
        itemName: l.itemName.trim() || undefined,
        hsnCode: l.hsnCode.trim() || undefined,
        quantity: Number(l.quantity),
        unitPrice: Number(l.unitPrice || '0'),
        gstRate: Number(l.gstRate || '0'),
      }));
    if (!invoiceForm.vendorId || !invoiceForm.invoiceNumber.trim() || !invoiceForm.invoiceDate) {
      setError('Vendor, invoice number and invoice date are required.');
      return;
    }
    if (lines.length === 0 && !invoiceForm.totalAmount) {
      setError('Add at least one invoice line or enter a total amount.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/ops/procurement/invoices', {
        method: 'POST',
        body: JSON.stringify({
          vendorId: invoiceForm.vendorId,
          poId: invoiceForm.poId || undefined,
          grnId: invoiceForm.grnId || undefined,
          invoiceNumber: invoiceForm.invoiceNumber.trim(),
          invoiceDate: invoiceForm.invoiceDate,
          supplierGstin: invoiceForm.supplierGstin.trim() || undefined,
          placeOfSupply: invoiceForm.placeOfSupply.trim() || undefined,
          invoiceType: invoiceForm.invoiceType,
          subtotal: Number(invoiceForm.subtotal || '0'),
          cgstAmount: invoiceForm.cgstAmount.trim() ? Number(invoiceForm.cgstAmount) : undefined,
          sgstAmount: invoiceForm.sgstAmount.trim() ? Number(invoiceForm.sgstAmount) : undefined,
          igstAmount: invoiceForm.igstAmount.trim() ? Number(invoiceForm.igstAmount) : undefined,
          cessAmount: invoiceForm.cessAmount.trim() ? Number(invoiceForm.cessAmount) : undefined,
          tdsAmount: invoiceForm.tdsAmount.trim() ? Number(invoiceForm.tdsAmount) : undefined,
          taxAmount:
            Number(invoiceForm.cgstAmount || '0') + Number(invoiceForm.sgstAmount || '0') + Number(invoiceForm.igstAmount || '0') + Number(invoiceForm.cessAmount || '0'),
          totalAmount: Number(invoiceForm.totalAmount || '0'),
          creditDays: invoiceForm.creditDays.trim() ? Number(invoiceForm.creditDays) : undefined,
          itcEligible: invoiceForm.itcEligible,
          reverseCharge: invoiceForm.reverseCharge,
          notes: invoiceForm.notes.trim() || undefined,
          lines,
        }),
      });
      setNotice('GST purchase invoice recorded');
      setInvoiceLines([{ itemCode: '', itemName: '', hsnCode: '', quantity: '1', unitPrice: '', gstRate: '5' }]);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record GST invoice');
    } finally {
      setBusy(false);
    }
  }

  async function lookupPortal() {
    if (!portalToken.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/ops/procurement/vendor-portal/portal/${encodeURIComponent(portalToken.trim())}/summary`);
      setPortalSummary(data && typeof data === 'object' ? data : null);
      setNotice('Vendor portal summary loaded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load vendor portal');
      setPortalSummary(null);
    } finally {
      setBusy(false);
    }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{tab}</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'GST / ITC' ? (
        <Stack gap={14}>
          <Can anyOf="ops:write:procurement">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>GST purchase invoice</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 190 }}>
                  <Select label="Vendor" value={invoiceForm.vendorId} onChange={(e) => setInvoiceForm({ ...invoiceForm, vendorId: e.target.value })}>
                    <option value="">Select vendor</option>
                    {vendors.map((v) => <option key={v.id} value={v.id}>{v.name} ({v.code})</option>)}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Select label="PO (optional)" value={invoiceForm.poId} onChange={(e) => setInvoiceForm({ ...invoiceForm, poId: e.target.value })}>
                    <option value="">None</option>
                    {orders.map((o) => <option key={o.id} value={o.id}>{o.number}</option>)}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Select label="GRN (optional)" value={invoiceForm.grnId} onChange={(e) => setInvoiceForm({ ...invoiceForm, grnId: e.target.value })}>
                    <option value="">None</option>
                    {receipts.map((r) => <option key={r.id} value={r.id}>{r.number}</option>)}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Invoice no." value={invoiceForm.invoiceNumber} onChange={(e) => setInvoiceForm({ ...invoiceForm, invoiceNumber: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Invoice date" type="date" value={invoiceForm.invoiceDate} onChange={(e) => setInvoiceForm({ ...invoiceForm, invoiceDate: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Supplier GSTIN" value={invoiceForm.supplierGstin} onChange={(e) => setInvoiceForm({ ...invoiceForm, supplierGstin: e.target.value.toUpperCase() })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Place of supply" value={invoiceForm.placeOfSupply} onChange={(e) => setInvoiceForm({ ...invoiceForm, placeOfSupply: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Select label="Invoice type" value={invoiceForm.invoiceType} onChange={(e) => setInvoiceForm({ ...invoiceForm, invoiceType: e.target.value })}>
                    {['GST', 'BILL_OF_SUPPLY', 'DEBIT_NOTE', 'CREDIT_NOTE'].map((t) => <option key={t} value={t}>{t}</option>)}
                  </Select>
                </div>
                <div style={{ width: 100 }}>
                  <Input label="CGST" type="number" value={invoiceForm.cgstAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, cgstAmount: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="SGST" type="number" value={invoiceForm.sgstAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, sgstAmount: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="IGST" type="number" value={invoiceForm.igstAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, igstAmount: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Cess" type="number" value={invoiceForm.cessAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, cessAmount: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="TDS" type="number" value={invoiceForm.tdsAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, tdsAmount: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Subtotal" type="number" value={invoiceForm.subtotal} onChange={(e) => setInvoiceForm({ ...invoiceForm, subtotal: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Total" type="number" value={invoiceForm.totalAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, totalAmount: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Credit days" type="number" value={invoiceForm.creditDays} onChange={(e) => setInvoiceForm({ ...invoiceForm, creditDays: e.target.value })} />
                </div>
                <label style={{ fontSize: 13, display: 'flex', gap: 6, alignItems: 'center' }}>
                  <input type="checkbox" checked={invoiceForm.itcEligible} onChange={(e) => setInvoiceForm({ ...invoiceForm, itcEligible: e.target.checked })} />
                  ITC eligible
                </label>
                <label style={{ fontSize: 13, display: 'flex', gap: 6, alignItems: 'center' }}>
                  <input type="checkbox" checked={invoiceForm.reverseCharge} onChange={(e) => setInvoiceForm({ ...invoiceForm, reverseCharge: e.target.checked })} />
                  Reverse charge
                </label>
              </div>
              {invoiceLines.map((line, index) => (
                <div key={index} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 130 }}>
                    <Input label="Item code" value={line.itemCode} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], itemCode: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label="Item name" value={line.itemName} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], itemName: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="HSN" value={line.hsnCode} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], hsnCode: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  <div style={{ width: 90 }}>
                    <Input label="Qty" type="number" value={line.quantity} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], quantity: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="Unit price" type="number" value={line.unitPrice} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], unitPrice: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  <div style={{ width: 90 }}>
                    <Input label="GST %" type="number" value={line.gstRate} onChange={(e) => { const next = [...invoiceLines]; next[index] = { ...next[index], gstRate: e.target.value }; setInvoiceLines(next); }} />
                  </div>
                  {invoiceLines.length > 1 ? (
                    <Button size="sm" variant="ghost" onClick={() => setInvoiceLines(invoiceLines.filter((_, i) => i !== index))}>Remove</Button>
                  ) : null}
                </div>
              ))}
              <div style={{ display: 'flex', gap: 8 }}>
                <Button size="sm" variant="outline" onClick={() => setInvoiceLines([...invoiceLines, { itemCode: '', itemName: '', hsnCode: '', quantity: '1', unitPrice: '', gstRate: '5' }])}>
                  Add line
                </Button>
                <Button size="sm" loading={busy} onClick={() => void createGstInvoice()}>
                  Record GST invoice
                </Button>
              </div>
            </Stack>
          </Can>

          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Invoice</TableHead>
                <TableHead>Vendor</TableHead>
                <TableHead>GSTIN</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>GST match</TableHead>
                <TableHead>Match status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {invoices.length === 0 ? <TableRow><TableCell colSpan={7}>No vendor invoices.</TableCell></TableRow> : null}
              {invoices.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.invoiceNumber} ({row.invoiceDate})</TableCell>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>{row.supplierGstin ?? '-'}</TableCell>
                  <TableCell>{formatInr(row.totalAmount)}</TableCell>
                  <TableCell>
                    <Badge variant={row.gstMatchStatus === 'MATCHED' ? 'success' : row.gstMatchStatus === 'MISMATCH' ? 'critical' : 'warning'}>{row.gstMatchStatus}</Badge>
                    {row.gstMismatchReason ? <div style={{ fontSize: 11, color: 'var(--sq-critical)' }}>{row.gstMismatchReason}</div> : null}
                  </TableCell>
                  <TableCell><Badge variant={row.matchStatus === 'MATCHED' || row.matchStatus === 'APPROVED' || row.matchStatus === 'PAID' ? 'success' : row.matchStatus === 'MISMATCH' ? 'critical' : 'warning'}>{row.matchStatus}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:procurement">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {row.matchStatus === 'PENDING' || row.matchStatus === 'MISMATCH' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/invoices/${row.id}/match`, { method: 'POST', body: '{}' }), 'Invoice matched')}>Match</Button>
                        ) : null}
                        {row.matchStatus === 'MATCHED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/invoices/${row.id}/approve`, { method: 'POST', body: '{}' }), 'Invoice approved and ITC opened')}>Approve</Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>GST ITC register</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Invoice</TableHead>
                <TableHead>GSTIN</TableHead>
                <TableHead>Taxable</TableHead>
                <TableHead>Total ITC</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Period</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {itc.length === 0 ? <TableRow><TableCell colSpan={7}>No ITC entries yet. Approve a matched GST invoice to open ITC.</TableCell></TableRow> : null}
              {itc.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.invoiceNumber} ({row.invoiceDate})</TableCell>
                  <TableCell>{row.supplierGstin ?? '-'}</TableCell>
                  <TableCell>{formatInr(row.taxableValue)}</TableCell>
                  <TableCell>{formatInr(row.totalItc)}</TableCell>
                  <TableCell><Badge variant={row.status === 'CLAIMED' ? 'success' : row.status === 'REVERSED' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge></TableCell>
                  <TableCell>{row.claimPeriod ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="ops:manage:gst_itc">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                        {row.status === 'OPEN' && row.eligible ? (
                          claimForm.id === row.id ? (
                            <>
                              <div style={{ width: 100 }}>
                                <Input label="Period YYYY-MM" value={claimForm.period} onChange={(e) => setClaimForm({ ...claimForm, period: e.target.value })} />
                              </div>
                              <Button size="sm" disabled={busy || !claimForm.period.trim()} onClick={() => void run(() => apiFetch(`/ops/procurement/gst/itc/${row.id}/claim`, { method: 'POST', body: JSON.stringify({ claimPeriod: claimForm.period.trim() }) }), 'ITC claimed').then(() => setClaimForm({ id: null, period: '', reason: '' }))}>
                                Confirm
                              </Button>
                            </>
                          ) : (
                            <Button size="sm" variant="outline" onClick={() => setClaimForm({ id: String(row.id), period: new Date().toISOString().slice(0, 7), reason: '' })}>Claim ITC</Button>
                          )
                        ) : null}
                        {row.status !== 'REVERSED' ? (
                          claimForm.id === row.id ? null : (
                            <Button size="sm" variant="ghost" onClick={() => setClaimForm({ id: String(row.id), period: '', reason: 'ITC reversal' })}>Reverse</Button>
                          )
                        ) : null}
                        {claimForm.id === row.id && row.status !== 'OPEN' ? (
                          <>
                            <div style={{ width: 160 }}>
                              <Input label="Reversal reason" value={claimForm.reason} onChange={(e) => setClaimForm({ ...claimForm, reason: e.target.value })} />
                            </div>
                            <Button size="sm" disabled={busy || !claimForm.reason.trim()} onClick={() => void run(() => apiFetch(`/ops/procurement/gst/itc/${row.id}/reverse`, { method: 'POST', body: JSON.stringify({ reason: claimForm.reason.trim() }) }), 'ITC reversed').then(() => setClaimForm({ id: null, period: '', reason: '' }))}>
                              Confirm reverse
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
        </Stack>
      ) : null}

      {tab === 'Vendor portal' ? (
        <Stack gap={14}>
          <Can anyOf="ops:manage:vendor_portal">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Vendor portal access tokens</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 220 }}>
                  <Select label="Vendor" value={accessForm.vendorId} onChange={(e) => setAccessForm({ ...accessForm, vendorId: e.target.value })}>
                    <option value="">Select vendor</option>
                    {vendors.map((v) => <option key={v.id} value={v.id}>{v.name} ({v.code})</option>)}
                  </Select>
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Contact email" value={accessForm.contactEmail} onChange={(e) => setAccessForm({ ...accessForm, contactEmail: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Notes" value={accessForm.notes} onChange={(e) => setAccessForm({ ...accessForm, notes: e.target.value })} />
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!accessForm.vendorId}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/ops/procurement/vendor-portal/access', {
                          method: 'POST',
                          body: JSON.stringify({
                            vendorId: accessForm.vendorId,
                            contactEmail: accessForm.contactEmail.trim() || undefined,
                            notes: accessForm.notes.trim() || undefined,
                          }),
                        }),
                      'Vendor portal access issued',
                    )
                  }
                >
                  Issue / refresh token
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>Portal token</TableHead>
                <TableHead>Contact</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Last used</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {access.length === 0 ? <TableRow><TableCell colSpan={6}>No vendor portal access issued.</TableCell></TableRow> : null}
              {access.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.vendorName ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell><code>{row.portalToken}</code></TableCell>
                  <TableCell>{row.contactEmail ?? '-'}</TableCell>
                  <TableCell><Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'ACTIVE' : 'DISABLED'}</Badge></TableCell>
                  <TableCell>{row.lastLoginAt ? new Date(row.lastLoginAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="ops:manage:vendor_portal">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/vendor-portal/access/${row.id}/toggle?active=${!row.active}`, { method: 'POST', body: '{}' }), 'Portal access updated')}>
                        {row.active ? 'Disable' : 'Enable'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Vendor portal view / submissions (token-authenticated)</div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
              <div style={{ width: 300 }}>
                <Input label="Portal token" value={portalToken} onChange={(e) => setPortalToken(e.target.value)} />
              </div>
              <Button size="sm" loading={busy} disabled={!portalToken.trim()} onClick={() => void lookupPortal()}>
                Load portal summary
              </Button>
            </div>
            {portalSummary ? (
              <div style={{ fontSize: 13 }}>
                <div><strong>Vendor:</strong> {String(portalSummary.vendorName)}</div>
                <div>Open orders: {asArray(portalSummary.openOrders).length} | Receipts: {asArray(portalSummary.receipts).length} | Invoices: {asArray(portalSummary.invoices).length}</div>
                <div style={{ marginTop: 8, fontWeight: 600 }}>Submit invoice as vendor</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 150 }}>
                    <Input label="Invoice no." value={portalInvoiceForm.invoiceNumber} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, invoiceNumber: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Invoice date" type="date" value={portalInvoiceForm.invoiceDate} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, invoiceDate: e.target.value })} />
                  </div>
                  <div style={{ width: 170 }}>
                    <Input label="Supplier GSTIN" value={portalInvoiceForm.supplierGstin} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, supplierGstin: e.target.value.toUpperCase() })} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="Subtotal" type="number" value={portalInvoiceForm.subtotal} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, subtotal: e.target.value })} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="Tax" type="number" value={portalInvoiceForm.taxAmount} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, taxAmount: e.target.value })} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="Total" type="number" value={portalInvoiceForm.totalAmount} onChange={(e) => setPortalInvoiceForm({ ...portalInvoiceForm, totalAmount: e.target.value })} />
                  </div>
                  <Button
                    size="sm"
                    loading={busy}
                    disabled={!portalInvoiceForm.invoiceNumber.trim() || !portalInvoiceForm.invoiceDate || !portalInvoiceForm.totalAmount}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/ops/procurement/vendor-portal/portal/${encodeURIComponent(portalToken.trim())}/invoices`, {
                            method: 'POST',
                            body: JSON.stringify({
                              invoiceNumber: portalInvoiceForm.invoiceNumber.trim(),
                              invoiceDate: portalInvoiceForm.invoiceDate,
                              subtotal: Number(portalInvoiceForm.subtotal || '0'),
                              taxAmount: Number(portalInvoiceForm.taxAmount || '0'),
                              totalAmount: Number(portalInvoiceForm.totalAmount),
                              supplierGstin: portalInvoiceForm.supplierGstin.trim() || undefined,
                            }),
                          }),
                        'Vendor invoice submitted',
                      )
                    }
                  >
                    Submit invoice
                  </Button>
                </div>
                <div style={{ marginTop: 8, fontWeight: 600 }}>Submit tender bid as vendor</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 240 }}>
                    <Select label="Tender" value={portalBidForm.tenderId} onChange={(e) => setPortalBidForm({ ...portalBidForm, tenderId: e.target.value })}>
                      <option value="">Select tender</option>
                      {tenders.map((t) => (
                        <option key={t.id} value={t.id}>
                          {t.tenderNumber} - {t.title} ({t.status})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Bid amount" type="number" value={portalBidForm.bidAmount} onChange={(e) => setPortalBidForm({ ...portalBidForm, bidAmount: e.target.value })} />
                  </div>
                  <Button
                    size="sm"
                    loading={busy}
                    disabled={!portalBidForm.tenderId.trim() || !portalBidForm.bidAmount}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/ops/procurement/vendor-portal/portal/${encodeURIComponent(portalToken.trim())}/bids`, {
                            method: 'POST',
                            body: JSON.stringify({
                              tenderId: portalBidForm.tenderId.trim(),
                              bidAmount: Number(portalBidForm.bidAmount),
                            }),
                          }),
                        'Vendor bid submitted',
                      )
                    }
                  >
                    Submit bid
                  </Button>
                </div>
              </div>
            ) : null}
          </Stack>
        </Stack>
      ) : null}

      {tab === 'Bin stock' ? (
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <a href="/procurement/print/stock-statement" target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
              Print procurement stock statement
            </a>
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
              Stock transfers rebalance bin balances between locations; GRN receipts land in CENTRAL_STORE.
            </span>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Location</TableHead>
                <TableHead>Item</TableHead>
                <TableHead>Batch</TableHead>
                <TableHead>Expiry</TableHead>
                <TableHead>Qty on hand</TableHead>
                <TableHead>Unit price</TableHead>
                <TableHead>Value</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {binStock.length === 0 ? <TableRow><TableCell colSpan={7}>No bin-level stock yet. Receive a GRN to seed CENTRAL_STORE.</TableCell></TableRow> : null}
              {binStock.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.location}</TableCell>
                  <TableCell>{row.itemName} ({row.itemCode})</TableCell>
                  <TableCell>{row.batchNumber ?? '-'}</TableCell>
                  <TableCell>{row.expiryDate ?? '-'}</TableCell>
                  <TableCell>{row.quantityOnHand}</TableCell>
                  <TableCell>{formatInr(row.unitPrice)}</TableCell>
                  <TableCell>{formatInr(Number(row.quantityOnHand) * Number(row.unitPrice || 0))}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
