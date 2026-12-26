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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface VendorAccount {
  id: string;
  vendorName: string;
  gstin: string | null;
  drugLicenceNo: string | null;
  email: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface GemTender {
  id: string;
  gemRef: string;
  title: string;
  category: string | null;
  estimatedValueInr: number;
  closingDate: string | null;
  status: string;
  awardedVendor: string | null;
}

interface PurchaseOrder {
  id: string;
  poNo: string;
  vendorName: string;
  itemName: string;
  quantity: number;
  rateInr: number;
  totalInr: number;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface GoodsReceiptNote {
  id: string;
  grnNo: string;
  poId: string | null;
  receivedDate: string;
  acceptedQty: number;
  rejectedQty: number;
  status: string;
  verifiedBy: string | null;
  verifiedAt: string | null;
}

interface PurchaseReturnNote {
  id: string;
  grnId: string | null;
  itemName: string;
  quantity: number;
  creditNoteInr: number | null;
  status: string;
}

interface ItcClaim {
  id: string;
  period: string;
  booksTaxInr: number;
  portalTaxInr: number;
  status: string;
  reconciledAt: string | null;
}

interface ExpiryAlert {
  id: string;
  itemName: string;
  batchNo: string | null;
  expiryDate: string;
  quantity: number;
  status: string;
  actionedBy: string | null;
  actionedAt: string | null;
}

interface StockForecast {
  id: string;
  itemName: string;
  period: string;
  forecastQty: number;
  actualQty: number | null;
  status: string;
}

interface ColdChainExcursion {
  id: string;
  location: string;
  minTempC: number;
  maxTempC: number;
  actionTaken: string | null;
  status: string;
  resolvedBy: string | null;
  resolvedAt: string | null;
}

interface Summary {
  pendingVendors: number;
  publishedTenders: number;
  pendingPurchaseOrders: number;
  pendingGrns: number;
  pendingReturns: number;
  pendingItcClaims: number;
  openExpiryAlerts: number;
  generatedForecasts: number;
  openColdChain: number;
}

const emptyVendorForm = { vendorName: '', gstin: '', drugLicenceNo: '', email: '' };
const emptyTenderForm = { gemRef: '', title: '', category: '', estimatedValueInr: '', closingDate: '' };
const emptyPoForm = { poNo: '', vendorName: '', itemName: '', quantity: '', rateInr: '', totalInr: '' };
const emptyGrnForm = { grnNo: '', poId: '', receivedDate: '', acceptedQty: '', rejectedQty: '0' };
const emptyReturnForm = { grnId: '', itemName: '', quantity: '', creditNoteInr: '' };
const emptyItcForm = { period: '', booksTaxInr: '', portalTaxInr: '' };
const emptyExpiryForm = { itemName: '', batchNo: '', expiryDate: '', quantity: '' };
const emptyForecastForm = { itemName: '', period: '', forecastQty: '', actualQty: '' };
const emptyColdForm = { location: '', minTempC: '', maxTempC: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (
    [
      'APPROVED',
      'AWARDED',
      'PUBLISHED',
      'ISSUED',
      'RECEIVED',
      'VERIFIED',
      'CREDITED',
      'MATCHED',
      'RECONCILED',
      'ACTIONED',
      'DISCARDED',
      'REVIEWED',
      'RESOLVED',
    ].includes(upper)
  ) {
    return 'success';
  }
  if (['REJECTED', 'CANCELLED', 'SUSPENDED', 'DISCREPANCY', 'MISMATCH'].includes(upper)) return 'critical';
  if (['PENDING', 'DRAFT', 'REQUESTED', 'OPEN', 'GENERATED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function VendorDepthWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('vendors');
  const [vendors, setVendors] = useState<VendorAccount[]>([]);
  const [tenders, setTenders] = useState<GemTender[]>([]);
  const [purchaseOrders, setPurchaseOrders] = useState<PurchaseOrder[]>([]);
  const [grns, setGrns] = useState<GoodsReceiptNote[]>([]);
  const [returns, setReturns] = useState<PurchaseReturnNote[]>([]);
  const [itcClaims, setItcClaims] = useState<ItcClaim[]>([]);
  const [expiryAlerts, setExpiryAlerts] = useState<ExpiryAlert[]>([]);
  const [forecasts, setForecasts] = useState<StockForecast[]>([]);
  const [coldChain, setColdChain] = useState<ColdChainExcursion[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [approver, setApprover] = useState('');
  const [coldAction, setColdAction] = useState('');

  const [vendorForm, setVendorForm] = useState(emptyVendorForm);
  const [tenderForm, setTenderForm] = useState(emptyTenderForm);
  const [poForm, setPoForm] = useState(emptyPoForm);
  const [grnForm, setGrnForm] = useState(emptyGrnForm);
  const [returnForm, setReturnForm] = useState(emptyReturnForm);
  const [itcForm, setItcForm] = useState(emptyItcForm);
  const [expiryForm, setExpiryForm] = useState(emptyExpiryForm);
  const [forecastForm, setForecastForm] = useState(emptyForecastForm);
  const [coldForm, setColdForm] = useState(emptyColdForm);

  const load = useCallback(async () => {
    try {
      const [vd, tn, po, gr, rt, itc, ex, fc, cc, sum] = await Promise.all([
        apiFetch<VendorAccount[]>('/vendor-depth/vendors').catch(() => [] as VendorAccount[]),
        apiFetch<GemTender[]>('/vendor-depth/gem-tenders').catch(() => [] as GemTender[]),
        apiFetch<PurchaseOrder[]>('/vendor-depth/purchase-orders').catch(() => [] as PurchaseOrder[]),
        apiFetch<GoodsReceiptNote[]>('/vendor-depth/grns').catch(() => [] as GoodsReceiptNote[]),
        apiFetch<PurchaseReturnNote[]>('/vendor-depth/returns').catch(() => [] as PurchaseReturnNote[]),
        apiFetch<ItcClaim[]>('/vendor-depth/itc-claims').catch(() => [] as ItcClaim[]),
        apiFetch<ExpiryAlert[]>('/vendor-depth/expiry-alerts').catch(() => [] as ExpiryAlert[]),
        apiFetch<StockForecast[]>('/vendor-depth/forecasts').catch(() => [] as StockForecast[]),
        apiFetch<ColdChainExcursion[]>('/vendor-depth/cold-chain').catch(() => [] as ColdChainExcursion[]),
        apiFetch<Summary>('/vendor-depth/summary').catch(() => null),
      ]);
      setVendors(Array.isArray(vd) ? vd : []);
      setTenders(Array.isArray(tn) ? tn : []);
      setPurchaseOrders(Array.isArray(po) ? po : []);
      setGrns(Array.isArray(gr) ? gr : []);
      setReturns(Array.isArray(rt) ? rt : []);
      setItcClaims(Array.isArray(itc) ? itc : []);
      setExpiryAlerts(Array.isArray(ex) ? ex : []);
      setForecasts(Array.isArray(fc) ? fc : []);
      setColdChain(Array.isArray(cc) ? cc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load vendor depth workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['vendordepth'], load);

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

  async function createVendor() {
    const ok = await act('/vendor-depth/vendors', 'vendor', {
      vendorName: vendorForm.vendorName,
      gstin: vendorForm.gstin || null,
      drugLicenceNo: vendorForm.drugLicenceNo || null,
      email: vendorForm.email || null,
    });
    if (ok) {
      setVendorForm(emptyVendorForm);
      setNotice('Vendor registered.');
    }
  }

  async function createTender() {
    const ok = await act('/vendor-depth/gem-tenders', 'tender', {
      gemRef: tenderForm.gemRef,
      title: tenderForm.title,
      category: tenderForm.category || null,
      estimatedValueInr: Number(tenderForm.estimatedValueInr),
      closingDate: tenderForm.closingDate || null,
    });
    if (ok) {
      setTenderForm(emptyTenderForm);
      setNotice('GeM tender recorded.');
    }
  }

  async function createPurchaseOrder() {
    const ok = await act('/vendor-depth/purchase-orders', 'po', {
      poNo: poForm.poNo,
      vendorName: poForm.vendorName,
      itemName: poForm.itemName,
      quantity: Number(poForm.quantity),
      rateInr: Number(poForm.rateInr),
      totalInr: poForm.totalInr ? Number(poForm.totalInr) : null,
    });
    if (ok) {
      setPoForm(emptyPoForm);
      setNotice('Purchase order created.');
    }
  }

  async function createGrn() {
    const ok = await act('/vendor-depth/grns', 'grn', {
      grnNo: grnForm.grnNo,
      poId: grnForm.poId || null,
      receivedDate: grnForm.receivedDate,
      acceptedQty: Number(grnForm.acceptedQty),
      rejectedQty: Number(grnForm.rejectedQty || '0'),
    });
    if (ok) {
      setGrnForm(emptyGrnForm);
      setNotice('GRN recorded.');
    }
  }

  async function createReturn() {
    const ok = await act('/vendor-depth/returns', 'return', {
      grnId: returnForm.grnId || null,
      itemName: returnForm.itemName,
      quantity: Number(returnForm.quantity),
      creditNoteInr: returnForm.creditNoteInr ? Number(returnForm.creditNoteInr) : null,
    });
    if (ok) {
      setReturnForm(emptyReturnForm);
      setNotice('Purchase return requested.');
    }
  }

  async function createItcClaim() {
    const ok = await act('/vendor-depth/itc-claims', 'itc', {
      period: itcForm.period,
      booksTaxInr: Number(itcForm.booksTaxInr),
      portalTaxInr: Number(itcForm.portalTaxInr),
    });
    if (ok) {
      setItcForm(emptyItcForm);
      setNotice('ITC claim recorded.');
    }
  }

  async function createExpiryAlert() {
    const ok = await act('/vendor-depth/expiry-alerts', 'expiry', {
      itemName: expiryForm.itemName,
      batchNo: expiryForm.batchNo || null,
      expiryDate: expiryForm.expiryDate,
      quantity: Number(expiryForm.quantity),
    });
    if (ok) {
      setExpiryForm(emptyExpiryForm);
      setNotice('Expiry alert recorded.');
    }
  }

  async function createForecast() {
    const ok = await act('/vendor-depth/forecasts', 'forecast', {
      itemName: forecastForm.itemName,
      period: forecastForm.period,
      forecastQty: Number(forecastForm.forecastQty),
      actualQty: forecastForm.actualQty ? Number(forecastForm.actualQty) : null,
    });
    if (ok) {
      setForecastForm(emptyForecastForm);
      setNotice('Stock forecast generated.');
    }
  }

  async function createColdChain() {
    const ok = await act('/vendor-depth/cold-chain', 'cold', {
      location: coldForm.location,
      minTempC: Number(coldForm.minTempC),
      maxTempC: Number(coldForm.maxTempC),
    });
    if (ok) {
      setColdForm(emptyColdForm);
      setNotice('Cold chain excursion recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Pending vendors', value: String(summary.pendingVendors ?? 0) },
        { label: 'Published tenders', value: String(summary.publishedTenders ?? 0) },
        { label: 'Draft purchase orders', value: String(summary.pendingPurchaseOrders ?? 0) },
        { label: 'GRNs to verify', value: String(summary.pendingGrns ?? 0) },
        { label: 'Pending returns', value: String(summary.pendingReturns ?? 0) },
        { label: 'Pending ITC claims', value: String(summary.pendingItcClaims ?? 0) },
        { label: 'Open expiry alerts', value: String(summary.openExpiryAlerts ?? 0) },
        { label: 'Generated forecasts', value: String(summary.generatedForecasts ?? 0) },
        { label: 'Open cold chain', value: String(summary.openColdChain ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Vendor Portal & Supply Depth')}
        description="GeM tenders, purchase orders, GRNs, purchase returns, ITC reconciliation, expiry alerts, stock forecasts and cold chain excursions."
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
            <TabsTrigger value="vendors">Vendors</TabsTrigger>
            <TabsTrigger value="tenders">GeM tenders</TabsTrigger>
            <TabsTrigger value="purchase-orders">Purchase orders</TabsTrigger>
            <TabsTrigger value="grns">GRNs</TabsTrigger>
            <TabsTrigger value="returns">Returns</TabsTrigger>
            <TabsTrigger value="itc-claims">ITC claims</TabsTrigger>
            <TabsTrigger value="expiry-alerts">Expiry alerts</TabsTrigger>
            <TabsTrigger value="forecasts">Forecasts</TabsTrigger>
            <TabsTrigger value="cold-chain">Cold chain</TabsTrigger>
          </TabsList>

          <TabsContent value="vendors">
            <Stack gap={16}>
              <Can anyOf="vendordepth:manage:vendor">
                <ContentPanel>
                  <Input label="Approver user ID" value={approver} onChange={(e) => setApprover(e.target.value)} />
                </ContentPanel>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor</TableHead>
                      <TableHead>GSTIN</TableHead>
                      <TableHead>Drug licence</TableHead>
                      <TableHead>Email</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vendors.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No vendor accounts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {vendors.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.gstin ?? '-'}</TableCell>
                        <TableCell>{row.drugLicenceNo ?? '-'}</TableCell>
                        <TableCell>{row.email ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:manage:vendor">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['PENDING', 'REJECTED', 'SUSPENDED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `vendor-${row.id}` || !approver.trim()}
                                  onClick={() =>
                                    void act(`/vendor-depth/vendors/${row.id}/status`, `vendor-${row.id}`, {
                                      status: 'APPROVED',
                                      approvedBy: approver.trim(),
                                    }, 'PATCH')
                                  }
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vendor-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/vendors/${row.id}/status`, `vendor-${row.id}`, { status: 'REJECTED' }, 'PATCH')
                                  }
                                >
                                  Reject
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vendor-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/vendors/${row.id}/status`, `vendor-${row.id}`, { status: 'SUSPENDED' }, 'PATCH')
                                  }
                                >
                                  Suspend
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

              <Can anyOf="vendordepth:manage:vendor">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register vendor</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Vendor name" value={vendorForm.vendorName} onChange={(e) => setVendorForm({ ...vendorForm, vendorName: e.target.value })} />
                    <Input label="GSTIN" value={vendorForm.gstin} onChange={(e) => setVendorForm({ ...vendorForm, gstin: e.target.value })} />
                    <Input label="Drug licence no" value={vendorForm.drugLicenceNo} onChange={(e) => setVendorForm({ ...vendorForm, drugLicenceNo: e.target.value })} />
                    <Input label="Vendor email" value={vendorForm.email} onChange={(e) => setVendorForm({ ...vendorForm, email: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'vendor' || !vendorForm.vendorName.trim()} onClick={() => void createVendor()}>
                      Create vendor
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tenders">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>GeM ref</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Estimated value (INR)</TableHead>
                      <TableHead>Closing date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Awarded vendor</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tenders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No GeM tenders recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {tenders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.gemRef}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.estimatedValueInr}</TableCell>
                        <TableCell>{row.closingDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.awardedVendor ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/gem-tenders/${row.id}/status`, `tender-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')
                                  }
                                >
                                  Publish
                                </Button>
                              ) : null}
                              {row.status === 'PUBLISHED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/gem-tenders/${row.id}/status`, `tender-${row.id}`, { status: 'AWARDED' }, 'PATCH')
                                  }
                                >
                                  Award
                                </Button>
                              ) : null}
                              {['DRAFT', 'PUBLISHED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/gem-tenders/${row.id}/status`, `tender-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                  }
                                >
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
              </ContentPanel>

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New GeM tender</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="GeM reference" value={tenderForm.gemRef} onChange={(e) => setTenderForm({ ...tenderForm, gemRef: e.target.value })} />
                    <Input label="Tender title" value={tenderForm.title} onChange={(e) => setTenderForm({ ...tenderForm, title: e.target.value })} />
                    <Input label="Tender category" value={tenderForm.category} onChange={(e) => setTenderForm({ ...tenderForm, category: e.target.value })} />
                    <Input
                      label="Estimated value (INR)"
                      value={tenderForm.estimatedValueInr}
                      onChange={(e) => setTenderForm({ ...tenderForm, estimatedValueInr: e.target.value })}
                    />
                    <Input
                      label="Closing date"
                      type="date"
                      value={tenderForm.closingDate}
                      onChange={(e) => setTenderForm({ ...tenderForm, closingDate: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'tender' || !tenderForm.gemRef.trim() || !tenderForm.title.trim() || !tenderForm.estimatedValueInr.trim()}
                      onClick={() => void createTender()}
                    >
                      Create tender
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="purchase-orders">
            <Stack gap={16}>
              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <Input label="Approver user ID" value={approver} onChange={(e) => setApprover(e.target.value)} />
                </ContentPanel>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>PO no</TableHead>
                      <TableHead>Vendor</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Qty</TableHead>
                      <TableHead>Rate (INR)</TableHead>
                      <TableHead>Total (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {purchaseOrders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No purchase orders recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {purchaseOrders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.poNo}</TableCell>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.rateInr}</TableCell>
                        <TableCell>{row.totalInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `po-${row.id}` || !approver.trim()}
                                  onClick={() =>
                                    void act(`/vendor-depth/purchase-orders/${row.id}/status`, `po-${row.id}`, {
                                      status: 'APPROVED',
                                      approvedBy: approver.trim(),
                                    }, 'PATCH')
                                  }
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `po-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/purchase-orders/${row.id}/status`, `po-${row.id}`, { status: 'ISSUED' }, 'PATCH')
                                  }
                                >
                                  Issue
                                </Button>
                              ) : null}
                              {row.status === 'ISSUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `po-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/purchase-orders/${row.id}/status`, `po-${row.id}`, { status: 'RECEIVED' }, 'PATCH')
                                  }
                                >
                                  Mark received
                                </Button>
                              ) : null}
                              {['DRAFT', 'APPROVED', 'ISSUED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `po-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/purchase-orders/${row.id}/status`, `po-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                  }
                                >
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
              </ContentPanel>

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New purchase order</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="PO number" value={poForm.poNo} onChange={(e) => setPoForm({ ...poForm, poNo: e.target.value })} />
                    <Input label="PO vendor name" value={poForm.vendorName} onChange={(e) => setPoForm({ ...poForm, vendorName: e.target.value })} />
                    <Input label="PO item name" value={poForm.itemName} onChange={(e) => setPoForm({ ...poForm, itemName: e.target.value })} />
                    <Input label="PO quantity" value={poForm.quantity} onChange={(e) => setPoForm({ ...poForm, quantity: e.target.value })} />
                    <Input label="PO rate (INR)" value={poForm.rateInr} onChange={(e) => setPoForm({ ...poForm, rateInr: e.target.value })} />
                    <Input label="PO total (INR)" value={poForm.totalInr} onChange={(e) => setPoForm({ ...poForm, totalInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'po' ||
                        !poForm.poNo.trim() ||
                        !poForm.vendorName.trim() ||
                        !poForm.itemName.trim() ||
                        !poForm.quantity.trim() ||
                        !poForm.rateInr.trim()
                      }
                      onClick={() => void createPurchaseOrder()}
                    >
                      Create purchase order
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="grns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>GRN no</TableHead>
                      <TableHead>PO</TableHead>
                      <TableHead>Received date</TableHead>
                      <TableHead>Accepted qty</TableHead>
                      <TableHead>Rejected qty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {grns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No GRNs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {grns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.grnNo}</TableCell>
                        <TableCell>{row.poId ? row.poId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.receivedDate}</TableCell>
                        <TableCell>{row.acceptedQty}</TableCell>
                        <TableCell>{row.rejectedQty}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `grn-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/grns/${row.id}/status`, `grn-${row.id}`, { status: 'VERIFIED' }, 'PATCH')
                                  }
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status === 'RECEIVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `grn-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/grns/${row.id}/status`, `grn-${row.id}`, { status: 'DISCREPANCY' }, 'PATCH')
                                  }
                                >
                                  Flag discrepancy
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

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New GRN</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="GRN number" value={grnForm.grnNo} onChange={(e) => setGrnForm({ ...grnForm, grnNo: e.target.value })} />
                    <Input label="GRN purchase order ID" value={grnForm.poId} onChange={(e) => setGrnForm({ ...grnForm, poId: e.target.value })} />
                    <Input
                      label="Received date"
                      type="date"
                      value={grnForm.receivedDate}
                      onChange={(e) => setGrnForm({ ...grnForm, receivedDate: e.target.value })}
                    />
                    <Input label="Accepted quantity" value={grnForm.acceptedQty} onChange={(e) => setGrnForm({ ...grnForm, acceptedQty: e.target.value })} />
                    <Input label="Rejected quantity" value={grnForm.rejectedQty} onChange={(e) => setGrnForm({ ...grnForm, rejectedQty: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'grn' || !grnForm.grnNo.trim() || !grnForm.receivedDate || !grnForm.acceptedQty.trim()}
                      onClick={() => void createGrn()}
                    >
                      Create GRN
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="returns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>GRN</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Credit note (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {returns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No purchase returns recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {returns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.grnId ? row.grnId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.creditNoteInr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `return-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/returns/${row.id}/status`, `return-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `return-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/returns/${row.id}/status`, `return-${row.id}`, { status: 'REJECTED' }, 'PATCH')
                                    }
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `return-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/returns/${row.id}/status`, `return-${row.id}`, { status: 'CREDITED' }, 'PATCH')
                                  }
                                >
                                  Mark credited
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

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New purchase return</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Return GRN ID" value={returnForm.grnId} onChange={(e) => setReturnForm({ ...returnForm, grnId: e.target.value })} />
                    <Input label="Return item name" value={returnForm.itemName} onChange={(e) => setReturnForm({ ...returnForm, itemName: e.target.value })} />
                    <Input label="Return quantity" value={returnForm.quantity} onChange={(e) => setReturnForm({ ...returnForm, quantity: e.target.value })} />
                    <Input
                      label="Credit note (INR)"
                      value={returnForm.creditNoteInr}
                      onChange={(e) => setReturnForm({ ...returnForm, creditNoteInr: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'return' || !returnForm.itemName.trim() || !returnForm.quantity.trim()}
                      onClick={() => void createReturn()}
                    >
                      Request return
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="itc-claims">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Books tax (INR)</TableHead>
                      <TableHead>Portal tax (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reconciled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {itcClaims.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ITC claims recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {itcClaims.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.booksTaxInr}</TableCell>
                        <TableCell>{row.portalTaxInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reconciledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `itc-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/itc-claims/${row.id}/status`, `itc-${row.id}`, { status: 'MATCHED' }, 'PATCH')
                                    }
                                  >
                                    Mark matched
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `itc-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/itc-claims/${row.id}/status`, `itc-${row.id}`, { status: 'MISMATCH' }, 'PATCH')
                                    }
                                  >
                                    Flag mismatch
                                  </Button>
                                </>
                              ) : null}
                              {['MATCHED', 'MISMATCH'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `itc-${row.id}`}
                                  onClick={() =>
                                    void act(`/vendor-depth/itc-claims/${row.id}/status`, `itc-${row.id}`, { status: 'RECONCILED' }, 'PATCH')
                                  }
                                >
                                  Reconcile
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

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New ITC claim</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="ITC period" value={itcForm.period} onChange={(e) => setItcForm({ ...itcForm, period: e.target.value })} />
                    <Input label="Books tax (INR)" value={itcForm.booksTaxInr} onChange={(e) => setItcForm({ ...itcForm, booksTaxInr: e.target.value })} />
                    <Input label="Portal tax (INR)" value={itcForm.portalTaxInr} onChange={(e) => setItcForm({ ...itcForm, portalTaxInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'itc' || !itcForm.period.trim() || !itcForm.booksTaxInr.trim() || !itcForm.portalTaxInr.trim()}
                      onClick={() => void createItcClaim()}
                    >
                      Create ITC claim
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="expiry-alerts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Expiry date</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actioned at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {expiryAlerts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No expiry alerts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {expiryAlerts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.expiryDate}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.actionedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `expiry-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/expiry-alerts/${row.id}/status`, `expiry-${row.id}`, { status: 'ACTIONED' }, 'PATCH')
                                    }
                                  >
                                    Mark actioned
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `expiry-${row.id}`}
                                    onClick={() =>
                                      void act(`/vendor-depth/expiry-alerts/${row.id}/status`, `expiry-${row.id}`, { status: 'DISCARDED' }, 'PATCH')
                                    }
                                  >
                                    Discard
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

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New expiry alert</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Expiry item name" value={expiryForm.itemName} onChange={(e) => setExpiryForm({ ...expiryForm, itemName: e.target.value })} />
                    <Input label="Expiry batch no" value={expiryForm.batchNo} onChange={(e) => setExpiryForm({ ...expiryForm, batchNo: e.target.value })} />
                    <Input
                      label="Expiry date"
                      type="date"
                      value={expiryForm.expiryDate}
                      onChange={(e) => setExpiryForm({ ...expiryForm, expiryDate: e.target.value })}
                    />
                    <Input label="Expiry quantity" value={expiryForm.quantity} onChange={(e) => setExpiryForm({ ...expiryForm, quantity: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'expiry' || !expiryForm.itemName.trim() || !expiryForm.expiryDate || !expiryForm.quantity.trim()}
                      onClick={() => void createExpiryAlert()}
                    >
                      Create expiry alert
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="forecasts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Forecast qty</TableHead>
                      <TableHead>Actual qty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {forecasts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No stock forecasts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {forecasts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.forecastQty}</TableCell>
                        <TableCell>{row.actualQty ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            {row.status === 'GENERATED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `forecast-${row.id}`}
                                onClick={() =>
                                  void act(`/vendor-depth/forecasts/${row.id}/status`, `forecast-${row.id}`, { status: 'REVIEWED' }, 'PATCH')
                                }
                              >
                                Mark reviewed
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New stock forecast</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Forecast item name" value={forecastForm.itemName} onChange={(e) => setForecastForm({ ...forecastForm, itemName: e.target.value })} />
                    <Input label="Forecast period" value={forecastForm.period} onChange={(e) => setForecastForm({ ...forecastForm, period: e.target.value })} />
                    <Input label="Forecast quantity" value={forecastForm.forecastQty} onChange={(e) => setForecastForm({ ...forecastForm, forecastQty: e.target.value })} />
                    <Input label="Actual quantity" value={forecastForm.actualQty} onChange={(e) => setForecastForm({ ...forecastForm, actualQty: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'forecast' || !forecastForm.itemName.trim() || !forecastForm.period.trim() || !forecastForm.forecastQty.trim()}
                      onClick={() => void createForecast()}
                    >
                      Generate forecast
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cold-chain">
            <Stack gap={16}>
              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <Input label="Action taken" value={coldAction} onChange={(e) => setColdAction(e.target.value)} />
                </ContentPanel>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Min temp (C)</TableHead>
                      <TableHead>Max temp (C)</TableHead>
                      <TableHead>Action taken</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {coldChain.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No cold chain excursions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {coldChain.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.minTempC}</TableCell>
                        <TableCell>{row.maxTempC}</TableCell>
                        <TableCell>{row.actionTaken ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="vendordepth:write:supply">
                            {row.status === 'OPEN' ? (
                              <Button
                                size="sm"
                                disabled={busy === `cold-${row.id}` || !coldAction.trim()}
                                onClick={() =>
                                  void act(`/vendor-depth/cold-chain/${row.id}/status`, `cold-${row.id}`, {
                                    status: 'RESOLVED',
                                    actionTaken: coldAction.trim(),
                                  }, 'PATCH')
                                }
                              >
                                Resolve
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="vendordepth:write:supply">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New cold chain excursion</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Cold chain location" value={coldForm.location} onChange={(e) => setColdForm({ ...coldForm, location: e.target.value })} />
                    <Input label="Min temp (C)" value={coldForm.minTempC} onChange={(e) => setColdForm({ ...coldForm, minTempC: e.target.value })} />
                    <Input label="Max temp (C)" value={coldForm.maxTempC} onChange={(e) => setColdForm({ ...coldForm, maxTempC: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'cold' || !coldForm.location.trim() || !coldForm.minTempC.trim() || !coldForm.maxTempC.trim()}
                      onClick={() => void createColdChain()}
                    >
                      Record excursion
                    </Button>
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
