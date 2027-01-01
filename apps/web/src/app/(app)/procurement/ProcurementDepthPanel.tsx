'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function ProcurementDepthPanel({ apiFetch, tab }: { apiFetch: ApiFetch; tab: string }) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [vendors, setVendors] = useState<Row[]>([]);
  const [orders, setOrders] = useState<Row[]>([]);
  const [receipts, setReceipts] = useState<Row[]>([]);
  const [invoices, setInvoices] = useState<Row[]>([]);
  const [scorecards, setScorecards] = useState<Row[]>([]);
  const [contracts, setContracts] = useState<Row[]>([]);
  const [tenders, setTenders] = useState<Row[]>([]);
  const [bids, setBids] = useState<Row[]>([]);
  const [selectedTender, setSelectedTender] = useState<string>('');
  const [transfers, setTransfers] = useState<Row[]>([]);
  const [tags, setTags] = useState<Row[]>([]);
  const [vendorPerf, setVendorPerf] = useState<Row[]>([]);

  const [invoiceForm, setInvoiceForm] = useState({ vendorId: '', poId: '', grnId: '', invoiceNumber: '', invoiceDate: '', subtotal: '', taxAmount: '', totalAmount: '', notes: '' });
  const [scoreForm, setScoreForm] = useState({ vendorId: '', periodStart: '', periodEnd: '', qualityScore: '', deliveryScore: '', priceScore: '', serviceScore: '', notes: '' });
  const [contractForm, setContractForm] = useState({ vendorId: '', contractRef: '', itemCode: '', itemName: '', rate: '', unit: 'UNIT', minQuantity: '0', validFrom: '', validTo: '', notes: '' });
  const [tenderForm, setTenderForm] = useState({ title: '', category: '', estimatedValue: '', submissionDeadline: '', description: '' });
  const [bidForm, setBidForm] = useState({ vendorId: '', bidAmount: '', notes: '' });
  const [awardVendor, setAwardVendor] = useState('');
  const [transferForm, setTransferForm] = useState({ fromLocation: '', toLocation: '', itemCode: '', itemName: '', quantity: '', batchNumber: '', notes: '' });
  const [tagForm, setTagForm] = useState({ itemCode: '', itemName: '', tagType: 'BARCODE', tagValue: '', batchNumber: '', location: '' });
  const [scanValue, setScanValue] = useState('');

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
      if (tab === 'Invoices') setInvoices(asArray(await apiFetch<Row[]>('/ops/procurement/invoices')));
      if (tab === 'Scorecards') setScorecards(asArray(await apiFetch<Row[]>('/ops/procurement/scorecards')));
      if (tab === 'Rate contracts') setContracts(asArray(await apiFetch<Row[]>('/ops/procurement/rate-contracts')));
      if (tab === 'Tenders') {
        setTenders(asArray(await apiFetch<Row[]>('/ops/procurement/tenders')));
        if (selectedTender) setBids(asArray(await apiFetch<Row[]>(`/ops/procurement/tenders/${selectedTender}/bids`).catch(() => [])));
      }
      if (tab === 'Stock transfers') setTransfers(asArray(await apiFetch<Row[]>('/ops/procurement/stock-transfers')));
      if (tab === 'Barcode / RFID') setTags(asArray(await apiFetch<Row[]>('/ops/procurement/stock-tags')));
      if (tab === 'Analytics') setVendorPerf(asArray(await apiFetch<Row[]>('/pharmacy/analytics/vendor-performance')));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load procurement data');
    }
  }, [apiFetch, tab, selectedTender]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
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

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{tab}</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'Invoices' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Select label="Vendor" value={invoiceForm.vendorId} onChange={(e) => setInvoiceForm({ ...invoiceForm, vendorId: e.target.value })}>
                  <option value="">Select vendor</option>
                  {vendors.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Select label="PO (optional)" value={invoiceForm.poId} onChange={(e) => setInvoiceForm({ ...invoiceForm, poId: e.target.value })}>
                  <option value="">None</option>
                  {orders.map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.number}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Select label="GRN (optional)" value={invoiceForm.grnId} onChange={(e) => setInvoiceForm({ ...invoiceForm, grnId: e.target.value })}>
                  <option value="">None</option>
                  {receipts.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.number}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Invoice no." value={invoiceForm.invoiceNumber} onChange={(e) => setInvoiceForm({ ...invoiceForm, invoiceNumber: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Invoice date" type="date" value={invoiceForm.invoiceDate} onChange={(e) => setInvoiceForm({ ...invoiceForm, invoiceDate: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Subtotal" type="number" value={invoiceForm.subtotal} onChange={(e) => setInvoiceForm({ ...invoiceForm, subtotal: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Tax" type="number" value={invoiceForm.taxAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, taxAmount: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Total" type="number" value={invoiceForm.totalAmount} onChange={(e) => setInvoiceForm({ ...invoiceForm, totalAmount: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!invoiceForm.vendorId || !invoiceForm.invoiceNumber.trim() || !invoiceForm.invoiceDate || !invoiceForm.totalAmount}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/invoices', {
                        method: 'POST',
                        body: JSON.stringify({
                          vendorId: invoiceForm.vendorId,
                          poId: invoiceForm.poId || undefined,
                          grnId: invoiceForm.grnId || undefined,
                          invoiceNumber: invoiceForm.invoiceNumber.trim(),
                          invoiceDate: invoiceForm.invoiceDate,
                          subtotal: Number(invoiceForm.subtotal) || 0,
                          taxAmount: Number(invoiceForm.taxAmount) || 0,
                          totalAmount: Number(invoiceForm.totalAmount),
                          notes: invoiceForm.notes || undefined,
                        }),
                      }),
                    'Invoice recorded',
                  )
                }
              >
                Add invoice
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Invoice</TableHead>
                <TableHead>Vendor</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>Matched</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {invoices.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No vendor invoices.</TableCell>
                </TableRow>
              ) : null}
              {invoices.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.invoiceNumber} ({row.invoiceDate})
                  </TableCell>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>{row.totalAmount}</TableCell>
                  <TableCell>{row.matchedAmount ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.matchStatus === 'PAID' ? 'success' : row.matchStatus === 'APPROVED' || row.matchStatus === 'MATCHED' ? 'information' : row.matchStatus === 'MISMATCH' ? 'critical' : 'warning'}>{row.matchStatus}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:procurement">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {row.matchStatus === 'PENDING' || row.matchStatus === 'MISMATCH' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/invoices/${row.id}/match`, { method: 'POST', body: '{}' }), 'Invoice matched')}>
                            Match
                          </Button>
                        ) : null}
                        {row.matchStatus === 'MATCHED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/invoices/${row.id}/approve`, { method: 'POST', body: '{}' }), 'Invoice approved')}>
                            Approve
                          </Button>
                        ) : null}
                        {row.matchStatus === 'APPROVED' || row.matchStatus === 'PARTIAL' ? (
                          <Button
                            size="sm"
                            disabled={busy}
                            onClick={() =>
                              void run(
                                () =>
                                  apiFetch(`/ops/procurement/invoices/${row.id}/pay`, {
                                    method: 'POST',
                                    body: JSON.stringify({ amount: Number(row.totalAmount) - Number(row.paidAmount || 0), reference: row.invoiceNumber }),
                                  }),
                                'Payment recorded',
                              )
                            }
                          >
                            Pay balance
                          </Button>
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

      {tab === 'Scorecards' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Select label="Vendor" value={scoreForm.vendorId} onChange={(e) => setScoreForm({ ...scoreForm, vendorId: e.target.value })}>
                  <option value="">Select vendor</option>
                  {vendors.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Period start" type="date" value={scoreForm.periodStart} onChange={(e) => setScoreForm({ ...scoreForm, periodStart: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Period end" type="date" value={scoreForm.periodEnd} onChange={(e) => setScoreForm({ ...scoreForm, periodEnd: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Quality (0-5)" type="number" value={scoreForm.qualityScore} onChange={(e) => setScoreForm({ ...scoreForm, qualityScore: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Delivery (0-5)" type="number" value={scoreForm.deliveryScore} onChange={(e) => setScoreForm({ ...scoreForm, deliveryScore: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Price (0-5)" type="number" value={scoreForm.priceScore} onChange={(e) => setScoreForm({ ...scoreForm, priceScore: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Service (0-5)" type="number" value={scoreForm.serviceScore} onChange={(e) => setScoreForm({ ...scoreForm, serviceScore: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!scoreForm.vendorId || !scoreForm.periodStart || !scoreForm.periodEnd}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/scorecards', {
                        method: 'POST',
                        body: JSON.stringify({
                          vendorId: scoreForm.vendorId,
                          periodStart: scoreForm.periodStart,
                          periodEnd: scoreForm.periodEnd,
                          qualityScore: scoreForm.qualityScore ? Number(scoreForm.qualityScore) : undefined,
                          deliveryScore: scoreForm.deliveryScore ? Number(scoreForm.deliveryScore) : undefined,
                          priceScore: scoreForm.priceScore ? Number(scoreForm.priceScore) : undefined,
                          serviceScore: scoreForm.serviceScore ? Number(scoreForm.serviceScore) : undefined,
                          notes: scoreForm.notes || undefined,
                        }),
                      }),
                    'Scorecard generated',
                  )
                }
              >
                Generate scorecard
              </Button>
              <Can anyOf="ops:manage:vendor_portal">
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!scoreForm.periodStart || !scoreForm.periodEnd}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/ops/procurement/scorecards/auto-generate', {
                          method: 'POST',
                          body: JSON.stringify({ periodStart: scoreForm.periodStart, periodEnd: scoreForm.periodEnd }),
                        }),
                      'Automated scorecards generated for active vendors',
                    )
                  }
                >
                  Auto-generate for all vendors
                </Button>
              </Can>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>Period</TableHead>
                <TableHead>Quality / Delivery / Price / Service</TableHead>
                <TableHead>Overall</TableHead>
                <TableHead>Orders / On-time / Defects</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {scorecards.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No scorecards yet.</TableCell>
                </TableRow>
              ) : null}
              {scorecards.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.periodStart} to {row.periodEnd}
                  </TableCell>
                  <TableCell>
                    {row.qualityScore} / {row.deliveryScore} / {row.priceScore} / {row.serviceScore}
                  </TableCell>
                  <TableCell>
                    <Badge variant={Number(row.overallScore) >= 4 ? 'success' : Number(row.overallScore) >= 3 ? 'warning' : 'critical'}>{row.overallScore}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.ordersCount} / {row.onTimeCount} / {row.defectCount}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Rate contracts' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 170 }}>
                <Select label="Vendor" value={contractForm.vendorId} onChange={(e) => setContractForm({ ...contractForm, vendorId: e.target.value })}>
                  <option value="">Select vendor</option>
                  {vendors.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 130 }}>
                <Input label="Contract ref" value={contractForm.contractRef} onChange={(e) => setContractForm({ ...contractForm, contractRef: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Item code" value={contractForm.itemCode} onChange={(e) => setContractForm({ ...contractForm, itemCode: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Item name" value={contractForm.itemName} onChange={(e) => setContractForm({ ...contractForm, itemName: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Rate" type="number" value={contractForm.rate} onChange={(e) => setContractForm({ ...contractForm, rate: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Valid from" type="date" value={contractForm.validFrom} onChange={(e) => setContractForm({ ...contractForm, validFrom: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Valid to" type="date" value={contractForm.validTo} onChange={(e) => setContractForm({ ...contractForm, validTo: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!contractForm.vendorId || !contractForm.itemCode.trim() || !contractForm.itemName.trim() || !contractForm.rate || !contractForm.validFrom || !contractForm.validTo}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/rate-contracts', {
                        method: 'POST',
                        body: JSON.stringify({
                          vendorId: contractForm.vendorId,
                          contractRef: contractForm.contractRef || undefined,
                          itemCode: contractForm.itemCode.trim(),
                          itemName: contractForm.itemName.trim(),
                          rate: Number(contractForm.rate),
                          unit: contractForm.unit,
                          minQuantity: Number(contractForm.minQuantity) || 0,
                          validFrom: contractForm.validFrom,
                          validTo: contractForm.validTo,
                          notes: contractForm.notes || undefined,
                        }),
                      }),
                    'Rate contract created',
                  )
                }
              >
                Add contract
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>Item</TableHead>
                <TableHead>Rate</TableHead>
                <TableHead>Validity</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {contracts.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No rate contracts.</TableCell>
                </TableRow>
              ) : null}
              {contracts.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{vendors.find((v) => v.id === row.vendorId)?.name ?? String(row.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.itemName} ({row.itemCode})
                  </TableCell>
                  <TableCell>
                    {row.rate} / {row.unit}
                  </TableCell>
                  <TableCell>
                    {row.validFrom} to {row.validTo}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'success' : row.status === 'SUSPENDED' ? 'warning' : 'neutral'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:procurement">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/rate-contracts/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: row.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE' }) }), 'Contract status updated')}>
                        {row.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Tenders' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Input label="Title" value={tenderForm.title} onChange={(e) => setTenderForm({ ...tenderForm, title: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Category" value={tenderForm.category} onChange={(e) => setTenderForm({ ...tenderForm, category: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Estimated value" type="number" value={tenderForm.estimatedValue} onChange={(e) => setTenderForm({ ...tenderForm, estimatedValue: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Submission deadline" type="date" value={tenderForm.submissionDeadline} onChange={(e) => setTenderForm({ ...tenderForm, submissionDeadline: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!tenderForm.title.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/tenders', {
                        method: 'POST',
                        body: JSON.stringify({
                          title: tenderForm.title.trim(),
                          category: tenderForm.category || undefined,
                          estimatedValue: tenderForm.estimatedValue ? Number(tenderForm.estimatedValue) : undefined,
                          submissionDeadline: tenderForm.submissionDeadline || undefined,
                          description: tenderForm.description || undefined,
                        }),
                      }),
                    'Tender created',
                  )
                }
              >
                Create tender
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Number</TableHead>
                <TableHead>Title</TableHead>
                <TableHead>Deadline</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {tenders.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No tenders.</TableCell>
                </TableRow>
              ) : null}
              {tenders.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.tenderNumber}</TableCell>
                  <TableCell>{row.title}</TableCell>
                  <TableCell>{row.submissionDeadline ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'AWARDED' ? 'success' : row.status === 'DRAFT' ? 'neutral' : 'information'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Button size="sm" variant="outline" onClick={() => setSelectedTender(row.id)}>
                        Bids
                      </Button>
                      <Can anyOf="ops:write:procurement">
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/tenders/${row.id}/publish`, { method: 'POST', body: '{}' }), 'Tender published')}>
                            Publish
                          </Button>
                        ) : null}
                        {row.status === 'PUBLISHED' || row.status === 'EVALUATION' ? (
                          <>
                            <Button
                              size="sm"
                              disabled={busy}
                              onClick={() =>
                                void run(
                                  () => apiFetch(`/ops/procurement/tenders/${row.id}/auto-award`, { method: 'POST', body: '{}' }),
                                  'Tender auto-awarded and rate contracts created',
                                )
                              }
                            >
                              Auto-award best bid
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy}
                              onClick={() =>
                                void run(
                                  () => apiFetch(`/ops/procurement/tenders/${row.id}/award`, { method: 'POST', body: JSON.stringify({ vendorId: awardVendor || undefined, bidId: bids.find((b) => b.tenderId === row.id && b.status === 'QUALIFIED')?.id }) }),
                                  'Tender awarded',
                                )
                              }
                            >
                              Award best qualified
                            </Button>
                          </>
                        ) : null}
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          {selectedTender ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Bids for {tenders.find((t) => t.id === selectedTender)?.tenderNumber}</h3>
              <Can anyOf="ops:write:procurement">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
                  <div style={{ width: 180 }}>
                    <Select label="Vendor" value={bidForm.vendorId} onChange={(e) => setBidForm({ ...bidForm, vendorId: e.target.value })}>
                      <option value="">Select vendor</option>
                      {vendors.map((v) => (
                        <option key={v.id} value={v.id}>
                          {v.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Bid amount" type="number" value={bidForm.bidAmount} onChange={(e) => setBidForm({ ...bidForm, bidAmount: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    disabled={!bidForm.vendorId || !bidForm.bidAmount}
                    onClick={() =>
                      void run(
                        () => apiFetch(`/ops/procurement/tenders/${selectedTender}/bids`, { method: 'POST', body: JSON.stringify({ vendorId: bidForm.vendorId, bidAmount: Number(bidForm.bidAmount), notes: bidForm.notes || undefined }) }),
                        'Bid submitted',
                      )
                    }
                  >
                    Submit bid
                  </Button>
                  <div style={{ width: 220 }}>
                    <Select label="Award override vendor" value={awardVendor} onChange={(e) => setAwardVendor(e.target.value)}>
                      <option value="">Use selected bid vendor</option>
                      {vendors.map((v) => (
                        <option key={v.id} value={v.id}>
                          {v.name} ({v.code})
                        </option>
                      ))}
                    </Select>
                  </div>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Vendor</TableHead>
                    <TableHead>Amount</TableHead>
                    <TableHead>Tech / Commercial</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {bids.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No bids for this tender.</TableCell>
                    </TableRow>
                  ) : null}
                  {bids.map((bid) => (
                    <TableRow key={bid.id}>
                      <TableCell>{vendors.find((v) => v.id === bid.vendorId)?.name ?? String(bid.vendorId).slice(0, 8)}</TableCell>
                      <TableCell>{bid.bidAmount}</TableCell>
                      <TableCell>
                        {bid.technicalScore ?? '-'} / {bid.commercialScore ?? '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={bid.status === 'SELECTED' ? 'success' : bid.status === 'QUALIFIED' ? 'information' : bid.status === 'DISQUALIFIED' ? 'critical' : 'neutral'}>{bid.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="ops:write:procurement">
                          {bid.status === 'SUBMITTED' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy}
                              onClick={() =>
                                void run(
                                  () => apiFetch(`/ops/procurement/tender-bids/${bid.id}/evaluate`, { method: 'POST', body: JSON.stringify({ technicalScore: 4, commercialScore: 4, status: 'QUALIFIED' }) }),
                                  'Bid evaluated',
                                )
                              }
                            >
                              Evaluate
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          ) : null}
        </Stack>
      ) : null}

      {tab === 'Stock transfers' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 150 }}>
                <Input label="From location" value={transferForm.fromLocation} onChange={(e) => setTransferForm({ ...transferForm, fromLocation: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="To location" value={transferForm.toLocation} onChange={(e) => setTransferForm({ ...transferForm, toLocation: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Item code" value={transferForm.itemCode} onChange={(e) => setTransferForm({ ...transferForm, itemCode: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Item name" value={transferForm.itemName} onChange={(e) => setTransferForm({ ...transferForm, itemName: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="Qty" type="number" value={transferForm.quantity} onChange={(e) => setTransferForm({ ...transferForm, quantity: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Batch" value={transferForm.batchNumber} onChange={(e) => setTransferForm({ ...transferForm, batchNumber: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!transferForm.fromLocation.trim() || !transferForm.toLocation.trim() || !transferForm.itemCode.trim() || !transferForm.itemName.trim() || !transferForm.quantity}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/stock-transfers', {
                        method: 'POST',
                        body: JSON.stringify({
                          fromLocation: transferForm.fromLocation.trim(),
                          toLocation: transferForm.toLocation.trim(),
                          notes: transferForm.notes || undefined,
                          lines: [
                            {
                              itemCode: transferForm.itemCode.trim(),
                              itemName: transferForm.itemName.trim(),
                              quantity: Number(transferForm.quantity),
                              batchNumber: transferForm.batchNumber || undefined,
                            },
                          ],
                        }),
                      }),
                    'Stock transfer created',
                  )
                }
              >
                Create transfer
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Number</TableHead>
                <TableHead>From → To</TableHead>
                <TableHead>Lines</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {transfers.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No stock transfers.</TableCell>
                </TableRow>
              ) : null}
              {transfers.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.transferNumber}</TableCell>
                  <TableCell>
                    {row.fromLocation} → {row.toLocation}
                  </TableCell>
                  <TableCell>{(row.lines ?? []).map((l: Row) => `${l.itemName} x${l.quantity}`).join(', ')}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'RECEIVED' ? 'success' : row.status === 'CANCELLED' ? 'critical' : 'information'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:procurement">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'REQUESTED' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/stock-transfers/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'IN_TRANSIT' }) }), 'Transfer shipped')}>
                            Ship
                          </Button>
                        ) : null}
                        {row.status === 'IN_TRANSIT' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/stock-transfers/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'RECEIVED' }) }), 'Transfer received')}>
                            Receive
                          </Button>
                        ) : null}
                        {row.status === 'REQUESTED' || row.status === 'IN_TRANSIT' ? (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/stock-transfers/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'CANCELLED' }) }), 'Transfer cancelled')}>
                            Cancel
                          </Button>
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

      {tab === 'Barcode / RFID' ? (
        <Stack gap={12}>
          <Can anyOf="ops:write:procurement">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 130 }}>
                <Input label="Item code" value={tagForm.itemCode} onChange={(e) => setTagForm({ ...tagForm, itemCode: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Item name" value={tagForm.itemName} onChange={(e) => setTagForm({ ...tagForm, itemName: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Select label="Tag type" value={tagForm.tagType} onChange={(e) => setTagForm({ ...tagForm, tagType: e.target.value })}>
                  <option value="BARCODE">BARCODE</option>
                  <option value="RFID">RFID</option>
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Tag value (auto if blank)" value={tagForm.tagValue} onChange={(e) => setTagForm({ ...tagForm, tagValue: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Batch" value={tagForm.batchNumber} onChange={(e) => setTagForm({ ...tagForm, batchNumber: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Location" value={tagForm.location} onChange={(e) => setTagForm({ ...tagForm, location: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!tagForm.itemCode.trim() || !tagForm.itemName.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ops/procurement/stock-tags', {
                        method: 'POST',
                        body: JSON.stringify({
                          itemCode: tagForm.itemCode.trim(),
                          itemName: tagForm.itemName.trim(),
                          tagType: tagForm.tagType,
                          tagValue: tagForm.tagValue.trim() || undefined,
                          batchNumber: tagForm.batchNumber || undefined,
                          location: tagForm.location || undefined,
                        }),
                      }),
                    'Tag created',
                  )
                }
              >
                Create tag
              </Button>
            </div>
          </Can>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 260 }}>
              <Input label="Scan barcode / RFID" value={scanValue} onChange={(e) => setScanValue(e.target.value)} />
            </div>
            <Button
              variant="outline"
              loading={busy}
              disabled={!scanValue.trim()}
              onClick={() => void run(() => apiFetch(`/ops/procurement/stock-tags/scan?value=${encodeURIComponent(scanValue.trim())}`, { method: 'POST', body: '{}' }), 'Tag scanned')}
            >
              Scan
            </Button>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Tag</TableHead>
                <TableHead>Item</TableHead>
                <TableHead>Batch / Location</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Last scanned</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {tags.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No barcode/RFID tags.</TableCell>
                </TableRow>
              ) : null}
              {tags.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.tagType}: {row.tagValue}
                  </TableCell>
                  <TableCell>
                    {row.itemName} ({row.itemCode})
                  </TableCell>
                  <TableCell>
                    {[row.batchNumber, row.location].filter(Boolean).join(' / ') || '-'}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'success' : row.status === 'VOID' ? 'critical' : 'information'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.lastScannedAt ? new Date(row.lastScannedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:procurement">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'ACTIVE' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/stock-tags/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'ISSUED' }) }), 'Tag issued')}>
                            Issue
                          </Button>
                        ) : null}
                        {row.status !== 'VOID' ? (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/ops/procurement/stock-tags/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'VOID' }) }), 'Tag voided')}>
                            Void
                          </Button>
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

      {tab === 'Analytics' ? (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Vendor</TableHead>
              <TableHead>Orders / Received</TableHead>
              <TableHead>Spend</TableHead>
              <TableHead>Avg lead days</TableHead>
              <TableHead>Invoices / Mismatch</TableHead>
              <TableHead>Score / Grade</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {vendorPerf.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No vendor performance data.</TableCell>
              </TableRow>
            ) : null}
            {vendorPerf.map((row) => (
              <TableRow key={row.vendorId}>
                <TableCell>{row.vendorName}</TableCell>
                <TableCell>
                  {row.orders} / {row.received}
                </TableCell>
                <TableCell>{row.totalSpend}</TableCell>
                <TableCell>{row.avgLeadDays != null ? Number(row.avgLeadDays).toFixed(1) : '-'}</TableCell>
                <TableCell>
                  {row.invoiceCount} / {row.mismatchedInvoices}
                </TableCell>
                <TableCell>
                  {row.avgScorecardScore ?? '-'} ({row.grade})
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      ) : null}
    </ContentPanel>
  );
}
