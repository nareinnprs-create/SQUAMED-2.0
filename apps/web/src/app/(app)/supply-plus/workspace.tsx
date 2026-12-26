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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface Vendor {
  id: string;
  vendorName: string;
  gstin: string | null;
  drugLicenceNo: string | null;
  licenceValidUntil: string | null;
  status: string;
  verifiedAt: string | null;
}

interface Tender {
  id: string;
  tenderNo: string;
  title: string;
  category: string | null;
  estimatedValueInr: number;
  status: string;
  closingDate: string | null;
  awardedVendor: string | null;
}

interface RateContract {
  id: string;
  vendorName: string;
  itemName: string;
  rateInr: number;
  validFrom: string;
  validUntil: string;
  status: string;
}

interface Grn {
  id: string;
  grnNo: string;
  poNo: string | null;
  vendorName: string;
  receivedDate: string;
  totalValueInr: number;
  gstInr: number;
  status: string;
}

interface PurchaseReturn {
  id: string;
  grnId: string | null;
  itemName: string;
  quantity: number;
  reason: string | null;
  creditNoteInr: number | null;
  status: string;
}

interface ColdChain {
  id: string;
  location: string;
  minTempC: number;
  maxTempC: number;
  recordedAt: string;
  excursion: boolean;
  actionTaken: string | null;
  status: string;
}

interface Consignment {
  id: string;
  vendorName: string;
  itemName: string;
  batchNo: string | null;
  quantity: number;
  consumedQty: number;
  status: string;
}

interface Itc {
  id: string;
  period: string;
  booksTaxInr: number;
  portalTaxInr: number;
  status: string;
  mismatchInr: number | null;
  reconciledAt: string | null;
}

interface Summary {
  pendingVendors: number;
  verifiedVendors: number;
  openTenders: number;
  activeRateContracts: number;
  pendingGrns: number;
  openReturns: number;
  coldChainExcursions: number;
  consignedImplants: number;
  pendingItc: number;
}

const emptyVendorForm = { vendorName: '', gstin: '', drugLicenceNo: '', licenceValidUntil: '' };
const emptyTenderForm = { tenderNo: '', title: '', category: '', estimatedValueInr: '', closingDate: '', awardedVendor: '' };
const emptyRateForm = { vendorName: '', itemName: '', rateInr: '', validFrom: '', validUntil: '' };
const emptyGrnForm = { grnNo: '', poNo: '', vendorName: '', receivedDate: '', totalValueInr: '', gstInr: '' };
const emptyReturnForm = { grnId: '', itemName: '', quantity: '', reason: '', creditNoteInr: '' };
const emptyColdChainForm = { location: '', minTempC: '', maxTempC: '', recordedAt: '', excursion: false, actionTaken: '' };
const emptyConsignmentForm = { vendorName: '', itemName: '', batchNo: '', quantity: '' };
const emptyItcForm = { period: '', booksTaxInr: '', portalTaxInr: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['VERIFIED', 'AWARDED', 'ACTIVE', 'RECEIVED', 'CREDITED', 'OK', 'RESOLVED', 'SETTLED', 'MATCHED', 'RECONCILED'].includes(upper)) {
    return 'success';
  }
  if (['REJECTED', 'CANCELLED', 'EXPIRED', 'TERMINATED', 'DISCREPANCY', 'EXCURSION', 'MISMATCH', 'RETURNED'].includes(upper)) {
    return 'critical';
  }
  if (['PENDING', 'REQUESTED', 'DRAFT', 'CONSIGNED', 'PARTIAL'].includes(upper)) return 'warning';
  if (['PUBLISHED', 'EVALUATED', 'APPROVED'].includes(upper)) return 'information';
  return 'neutral';
}

export function SupplyPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('vendors');
  const [vendors, setVendors] = useState<Vendor[]>([]);
  const [tenders, setTenders] = useState<Tender[]>([]);
  const [rateContracts, setRateContracts] = useState<RateContract[]>([]);
  const [grns, setGrns] = useState<Grn[]>([]);
  const [returns, setReturns] = useState<PurchaseReturn[]>([]);
  const [coldChain, setColdChain] = useState<ColdChain[]>([]);
  const [consignments, setConsignments] = useState<Consignment[]>([]);
  const [itc, setItc] = useState<Itc[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [vendorForm, setVendorForm] = useState(emptyVendorForm);
  const [tenderForm, setTenderForm] = useState(emptyTenderForm);
  const [rateForm, setRateForm] = useState(emptyRateForm);
  const [grnForm, setGrnForm] = useState(emptyGrnForm);
  const [returnForm, setReturnForm] = useState(emptyReturnForm);
  const [coldChainForm, setColdChainForm] = useState(emptyColdChainForm);
  const [consignmentForm, setConsignmentForm] = useState(emptyConsignmentForm);
  const [itcForm, setItcForm] = useState(emptyItcForm);

  const load = useCallback(async () => {
    try {
      const [vd, tn, rc, gr, rt, cc, cs, it, sum] = await Promise.all([
        apiFetch<Vendor[]>('/supply-plus/vendors').catch(() => [] as Vendor[]),
        apiFetch<Tender[]>('/supply-plus/tenders').catch(() => [] as Tender[]),
        apiFetch<RateContract[]>('/supply-plus/rate-contracts').catch(() => [] as RateContract[]),
        apiFetch<Grn[]>('/supply-plus/grns').catch(() => [] as Grn[]),
        apiFetch<PurchaseReturn[]>('/supply-plus/returns').catch(() => [] as PurchaseReturn[]),
        apiFetch<ColdChain[]>('/supply-plus/cold-chain').catch(() => [] as ColdChain[]),
        apiFetch<Consignment[]>('/supply-plus/consignments').catch(() => [] as Consignment[]),
        apiFetch<Itc[]>('/supply-plus/itc-reconciliation').catch(() => [] as Itc[]),
        apiFetch<Summary>('/supply-plus/summary').catch(() => null),
      ]);
      setVendors(Array.isArray(vd) ? vd : []);
      setTenders(Array.isArray(tn) ? tn : []);
      setRateContracts(Array.isArray(rc) ? rc : []);
      setGrns(Array.isArray(gr) ? gr : []);
      setReturns(Array.isArray(rt) ? rt : []);
      setColdChain(Array.isArray(cc) ? cc : []);
      setConsignments(Array.isArray(cs) ? cs : []);
      setItc(Array.isArray(it) ? it : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load supply chain compliance workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['supplyplus'], load);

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
    const ok = await act('/supply-plus/vendors', 'vendor', {
      vendorName: vendorForm.vendorName,
      gstin: vendorForm.gstin || null,
      drugLicenceNo: vendorForm.drugLicenceNo || null,
      licenceValidUntil: vendorForm.licenceValidUntil || null,
    });
    if (ok) {
      setVendorForm(emptyVendorForm);
      setNotice('Vendor qualification saved.');
    }
  }

  async function createTender() {
    const ok = await act('/supply-plus/tenders', 'tender', {
      tenderNo: tenderForm.tenderNo,
      title: tenderForm.title,
      category: tenderForm.category || null,
      estimatedValueInr: Number(tenderForm.estimatedValueInr || 0),
      closingDate: tenderForm.closingDate || null,
      awardedVendor: tenderForm.awardedVendor || null,
    });
    if (ok) {
      setTenderForm(emptyTenderForm);
      setNotice('Tender saved.');
    }
  }

  async function createRateContract() {
    const ok = await act('/supply-plus/rate-contracts', 'rate', {
      vendorName: rateForm.vendorName,
      itemName: rateForm.itemName,
      rateInr: Number(rateForm.rateInr),
      validFrom: rateForm.validFrom,
      validUntil: rateForm.validUntil,
    });
    if (ok) {
      setRateForm(emptyRateForm);
      setNotice('Rate contract saved.');
    }
  }

  async function createGrn() {
    const ok = await act('/supply-plus/grns', 'grn', {
      grnNo: grnForm.grnNo,
      poNo: grnForm.poNo || null,
      vendorName: grnForm.vendorName,
      receivedDate: grnForm.receivedDate,
      totalValueInr: Number(grnForm.totalValueInr),
      gstInr: Number(grnForm.gstInr || 0),
    });
    if (ok) {
      setGrnForm(emptyGrnForm);
      setNotice('GRN saved.');
    }
  }

  async function createReturn() {
    const ok = await act('/supply-plus/returns', 'return', {
      grnId: returnForm.grnId || null,
      itemName: returnForm.itemName,
      quantity: Number(returnForm.quantity),
      reason: returnForm.reason || null,
      creditNoteInr: returnForm.creditNoteInr ? Number(returnForm.creditNoteInr) : null,
    });
    if (ok) {
      setReturnForm(emptyReturnForm);
      setNotice('Purchase return saved.');
    }
  }

  async function createColdChain() {
    const ok = await act('/supply-plus/cold-chain', 'cold', {
      location: coldChainForm.location,
      minTempC: Number(coldChainForm.minTempC),
      maxTempC: Number(coldChainForm.maxTempC),
      recordedAt: coldChainForm.recordedAt ? new Date(coldChainForm.recordedAt).toISOString() : null,
      excursion: coldChainForm.excursion,
      actionTaken: coldChainForm.actionTaken || null,
    });
    if (ok) {
      setColdChainForm(emptyColdChainForm);
      setNotice('Cold-chain log saved.');
    }
  }

  async function createConsignment() {
    const ok = await act('/supply-plus/consignments', 'consignment', {
      vendorName: consignmentForm.vendorName,
      itemName: consignmentForm.itemName,
      batchNo: consignmentForm.batchNo || null,
      quantity: Number(consignmentForm.quantity),
    });
    if (ok) {
      setConsignmentForm(emptyConsignmentForm);
      setNotice('Consignment saved.');
    }
  }

  async function createItc() {
    const ok = await act('/supply-plus/itc-reconciliation', 'itc', {
      period: itcForm.period,
      booksTaxInr: Number(itcForm.booksTaxInr),
      portalTaxInr: Number(itcForm.portalTaxInr),
    });
    if (ok) {
      setItcForm(emptyItcForm);
      setNotice('ITC reconciliation saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Pending vendors', value: String(summary.pendingVendors ?? 0) },
        { label: 'Verified vendors', value: String(summary.verifiedVendors ?? 0) },
        { label: 'Open tenders', value: String(summary.openTenders ?? 0) },
        { label: 'Active rate contracts', value: String(summary.activeRateContracts ?? 0) },
        { label: 'Pending GRNs', value: String(summary.pendingGrns ?? 0) },
        { label: 'Open returns', value: String(summary.openReturns ?? 0) },
        { label: 'Cold chain excursions', value: String(summary.coldChainExcursions ?? 0) },
        { label: 'Consigned implants', value: String(summary.consignedImplants ?? 0) },
        { label: 'Pending ITC', value: String(summary.pendingItc ?? 0) },
      ]
    : [];

  const gridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 };

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Supply Chain Compliance Plus')}
        description="Vendor qualification, tenders, rate contracts, GRNs, returns, cold chain, implant consignments and ITC reconciliation."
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
            <TabsTrigger value="tenders">Tenders</TabsTrigger>
            <TabsTrigger value="rate-contracts">Rate contracts</TabsTrigger>
            <TabsTrigger value="grns">GRNs</TabsTrigger>
            <TabsTrigger value="returns">Returns</TabsTrigger>
            <TabsTrigger value="cold-chain">Cold chain</TabsTrigger>
            <TabsTrigger value="consignments">Consignments</TabsTrigger>
            <TabsTrigger value="itc">ITC</TabsTrigger>
          </TabsList>

          <TabsContent value="vendors">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor</TableHead>
                      <TableHead>GSTIN</TableHead>
                      <TableHead>Drug licence</TableHead>
                      <TableHead>Licence valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vendors.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No vendors recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {vendors.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.gstin ?? '-'}</TableCell>
                        <TableCell>{row.drugLicenceNo ?? '-'}</TableCell>
                        <TableCell>{row.licenceValidUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:manage:vendor">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `vendor-${row.id}`}
                                  onClick={() => void act(`/supply-plus/vendors/${row.id}/status`, `vendor-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vendor-${row.id}`}
                                  onClick={() => void act(`/supply-plus/vendors/${row.id}/status`, `vendor-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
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

              <Can anyOf="supplyplus:manage:vendor">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add vendor qualification</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Vendor name" value={vendorForm.vendorName} onChange={(e) => setVendorForm({ ...vendorForm, vendorName: e.target.value })} />
                      <Input label="GSTIN" value={vendorForm.gstin} onChange={(e) => setVendorForm({ ...vendorForm, gstin: e.target.value })} />
                      <Input label="Drug licence no" value={vendorForm.drugLicenceNo} onChange={(e) => setVendorForm({ ...vendorForm, drugLicenceNo: e.target.value })} />
                      <Input label="Licence valid until" type="date" value={vendorForm.licenceValidUntil} onChange={(e) => setVendorForm({ ...vendorForm, licenceValidUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'vendor' || !vendorForm.vendorName.trim()} onClick={() => void createVendor()}>
                        Create vendor
                      </Button>
                    </div>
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
                      <TableHead>Tender no</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Estimated value (INR)</TableHead>
                      <TableHead>Closing date</TableHead>
                      <TableHead>Awarded vendor</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tenders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No tenders recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {tenders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tenderNo}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.estimatedValueInr}</TableCell>
                        <TableCell>{row.closingDate ?? '-'}</TableCell>
                        <TableCell>{row.awardedVendor ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() => void act(`/supply-plus/tenders/${row.id}/status`, `tender-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')}
                                >
                                  Publish
                                </Button>
                              ) : null}
                              {['PUBLISHED', 'EVALUATED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() => void act(`/supply-plus/tenders/${row.id}/status`, `tender-${row.id}`, { status: 'AWARDED' }, 'PATCH')}
                                >
                                  Award
                                </Button>
                              ) : null}
                              {!['CANCELLED', 'AWARDED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tender-${row.id}`}
                                  onClick={() => void act(`/supply-plus/tenders/${row.id}/status`, `tender-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New tender</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Tender no" value={tenderForm.tenderNo} onChange={(e) => setTenderForm({ ...tenderForm, tenderNo: e.target.value })} />
                      <Input label="Tender title" value={tenderForm.title} onChange={(e) => setTenderForm({ ...tenderForm, title: e.target.value })} />
                      <Input label="Tender category" value={tenderForm.category} onChange={(e) => setTenderForm({ ...tenderForm, category: e.target.value })} />
                      <Input label="Estimated value (INR)" value={tenderForm.estimatedValueInr} onChange={(e) => setTenderForm({ ...tenderForm, estimatedValueInr: e.target.value })} />
                      <Input label="Tender closing date" type="date" value={tenderForm.closingDate} onChange={(e) => setTenderForm({ ...tenderForm, closingDate: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'tender' || !tenderForm.tenderNo.trim() || !tenderForm.title.trim()} onClick={() => void createTender()}>
                        Create tender
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rate-contracts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Rate (INR)</TableHead>
                      <TableHead>Valid from</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rateContracts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No rate contracts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {rateContracts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.rateInr}</TableCell>
                        <TableCell>{row.validFrom}</TableCell>
                        <TableCell>{row.validUntil}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `rate-${row.id}`}
                                onClick={() => void act(`/supply-plus/rate-contracts/${row.id}/status`, `rate-${row.id}`, { status: 'TERMINATED' }, 'PATCH')}
                              >
                                Terminate
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New rate contract</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Contract vendor name" value={rateForm.vendorName} onChange={(e) => setRateForm({ ...rateForm, vendorName: e.target.value })} />
                      <Input label="Contract item name" value={rateForm.itemName} onChange={(e) => setRateForm({ ...rateForm, itemName: e.target.value })} />
                      <Input label="Contract rate (INR)" value={rateForm.rateInr} onChange={(e) => setRateForm({ ...rateForm, rateInr: e.target.value })} />
                      <Input label="Contract valid from" type="date" value={rateForm.validFrom} onChange={(e) => setRateForm({ ...rateForm, validFrom: e.target.value })} />
                      <Input label="Contract valid until" type="date" value={rateForm.validUntil} onChange={(e) => setRateForm({ ...rateForm, validUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'rate' ||
                          !rateForm.vendorName.trim() ||
                          !rateForm.itemName.trim() ||
                          !rateForm.rateInr.trim() ||
                          !rateForm.validFrom ||
                          !rateForm.validUntil
                        }
                        onClick={() => void createRateContract()}
                      >
                        Create rate contract
                      </Button>
                    </div>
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
                      <TableHead>PO no</TableHead>
                      <TableHead>Vendor</TableHead>
                      <TableHead>Received date</TableHead>
                      <TableHead>Total value (INR)</TableHead>
                      <TableHead>GST (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {grns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No GRNs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {grns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.grnNo}</TableCell>
                        <TableCell>{row.poNo ?? '-'}</TableCell>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.receivedDate}</TableCell>
                        <TableCell>{row.totalValueInr}</TableCell>
                        <TableCell>{row.gstInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECEIVED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `grn-${row.id}`}
                                    onClick={() => void act(`/supply-plus/grns/${row.id}/status`, `grn-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                  >
                                    Verify
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `grn-${row.id}`}
                                    onClick={() => void act(`/supply-plus/grns/${row.id}/status`, `grn-${row.id}`, { status: 'DISCREPANCY' }, 'PATCH')}
                                  >
                                    Flag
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New GRN</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="GRN no" value={grnForm.grnNo} onChange={(e) => setGrnForm({ ...grnForm, grnNo: e.target.value })} />
                      <Input label="PO no" value={grnForm.poNo} onChange={(e) => setGrnForm({ ...grnForm, poNo: e.target.value })} />
                      <Input label="GRN vendor name" value={grnForm.vendorName} onChange={(e) => setGrnForm({ ...grnForm, vendorName: e.target.value })} />
                      <Input label="GRN received date" type="date" value={grnForm.receivedDate} onChange={(e) => setGrnForm({ ...grnForm, receivedDate: e.target.value })} />
                      <Input label="GRN total value (INR)" value={grnForm.totalValueInr} onChange={(e) => setGrnForm({ ...grnForm, totalValueInr: e.target.value })} />
                      <Input label="GRN GST (INR)" value={grnForm.gstInr} onChange={(e) => setGrnForm({ ...grnForm, gstInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'grn' || !grnForm.grnNo.trim() || !grnForm.vendorName.trim() || !grnForm.receivedDate || !grnForm.totalValueInr.trim()}
                        onClick={() => void createGrn()}
                      >
                        Create GRN
                      </Button>
                    </div>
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
                      <TableHead>GRN</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Credit note (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {returns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No purchase returns recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {returns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.grnId ? row.grnId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>{row.creditNoteInr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `return-${row.id}`}
                                  onClick={() => void act(`/supply-plus/returns/${row.id}/status`, `return-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `return-${row.id}`}
                                  onClick={() => void act(`/supply-plus/returns/${row.id}/status`, `return-${row.id}`, { status: 'CREDITED' }, 'PATCH')}
                                >
                                  Credit
                                </Button>
                              ) : null}
                              {['REQUESTED', 'APPROVED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `return-${row.id}`}
                                  onClick={() => void act(`/supply-plus/returns/${row.id}/status`, `return-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New purchase return</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Return GRN ID" value={returnForm.grnId} onChange={(e) => setReturnForm({ ...returnForm, grnId: e.target.value })} />
                      <Input label="Return item name" value={returnForm.itemName} onChange={(e) => setReturnForm({ ...returnForm, itemName: e.target.value })} />
                      <Input label="Return quantity" value={returnForm.quantity} onChange={(e) => setReturnForm({ ...returnForm, quantity: e.target.value })} />
                      <Input label="Return credit note (INR)" value={returnForm.creditNoteInr} onChange={(e) => setReturnForm({ ...returnForm, creditNoteInr: e.target.value })} />
                    </div>
                    <Input label="Return reason" value={returnForm.reason} onChange={(e) => setReturnForm({ ...returnForm, reason: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'return' || !returnForm.itemName.trim() || !returnForm.quantity.trim()}
                        onClick={() => void createReturn()}
                      >
                        Create return
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cold-chain">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Min temp (C)</TableHead>
                      <TableHead>Max temp (C)</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead>Excursion</TableHead>
                      <TableHead>Action taken</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {coldChain.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No cold-chain logs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {coldChain.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.minTempC}</TableCell>
                        <TableCell>{row.maxTempC}</TableCell>
                        <TableCell>{row.recordedAt}</TableCell>
                        <TableCell>{row.excursion ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.actionTaken ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OK' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cold-${row.id}`}
                                  onClick={() => void act(`/supply-plus/cold-chain/${row.id}/status`, `cold-${row.id}`, { status: 'EXCURSION' }, 'PATCH')}
                                >
                                  Flag excursion
                                </Button>
                              ) : null}
                              {row.status === 'EXCURSION' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cold-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/supply-plus/cold-chain/${row.id}/status`,
                                      `cold-${row.id}`,
                                      { status: 'RESOLVED', actionTaken: row.actionTaken ?? 'Corrective action recorded' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Resolve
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New cold-chain log</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Cold-chain location" value={coldChainForm.location} onChange={(e) => setColdChainForm({ ...coldChainForm, location: e.target.value })} />
                      <Input label="Min temp (C)" value={coldChainForm.minTempC} onChange={(e) => setColdChainForm({ ...coldChainForm, minTempC: e.target.value })} />
                      <Input label="Max temp (C)" value={coldChainForm.maxTempC} onChange={(e) => setColdChainForm({ ...coldChainForm, maxTempC: e.target.value })} />
                      <Input label="Recorded at" type="datetime-local" value={coldChainForm.recordedAt} onChange={(e) => setColdChainForm({ ...coldChainForm, recordedAt: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={coldChainForm.excursion}
                        onChange={(e) => setColdChainForm({ ...coldChainForm, excursion: e.target.checked })}
                      />
                      Temperature excursion observed
                    </label>
                    <Textarea
                      aria-label="Cold-chain action taken"
                      rows={2}
                      value={coldChainForm.actionTaken}
                      onChange={(e) => setColdChainForm({ ...coldChainForm, actionTaken: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'cold' || !coldChainForm.location.trim() || !coldChainForm.minTempC.trim() || !coldChainForm.maxTempC.trim()}
                        onClick={() => void createColdChain()}
                      >
                        Create cold-chain log
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consignments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Consumed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consignments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No implant consignments recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {consignments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.consumedQty}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'CONSIGNED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `consignment-${row.id}`}
                                  onClick={() => void act(`/supply-plus/consignments/${row.id}/status`, `consignment-${row.id}`, { status: 'PARTIAL', consumedQty: 1 }, 'PATCH')}
                                >
                                  Partial use
                                </Button>
                              ) : null}
                              {['CONSIGNED', 'PARTIAL'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `consignment-${row.id}`}
                                  onClick={() => void act(`/supply-plus/consignments/${row.id}/status`, `consignment-${row.id}`, { status: 'SETTLED' }, 'PATCH')}
                                >
                                  Settle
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New implant consignment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Consignment vendor name" value={consignmentForm.vendorName} onChange={(e) => setConsignmentForm({ ...consignmentForm, vendorName: e.target.value })} />
                      <Input label="Consignment item name" value={consignmentForm.itemName} onChange={(e) => setConsignmentForm({ ...consignmentForm, itemName: e.target.value })} />
                      <Input label="Consignment batch no" value={consignmentForm.batchNo} onChange={(e) => setConsignmentForm({ ...consignmentForm, batchNo: e.target.value })} />
                      <Input label="Consignment quantity" value={consignmentForm.quantity} onChange={(e) => setConsignmentForm({ ...consignmentForm, quantity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'consignment' || !consignmentForm.vendorName.trim() || !consignmentForm.itemName.trim() || !consignmentForm.quantity.trim()}
                        onClick={() => void createConsignment()}
                      >
                        Create consignment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="itc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Books tax (INR)</TableHead>
                      <TableHead>Portal tax (INR)</TableHead>
                      <TableHead>Mismatch (INR)</TableHead>
                      <TableHead>Reconciled at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {itc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No ITC reconciliation records.</TableCell>
                      </TableRow>
                    ) : null}
                    {itc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.booksTaxInr}</TableCell>
                        <TableCell>{row.portalTaxInr}</TableCell>
                        <TableCell>{row.mismatchInr ?? '-'}</TableCell>
                        <TableCell>{row.reconciledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="supplyplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `itc-${row.id}`}
                                  onClick={() => void act(`/supply-plus/itc-reconciliation/${row.id}/status`, `itc-${row.id}`, { status: 'MISMATCH' }, 'PATCH')}
                                >
                                  Flag mismatch
                                </Button>
                              ) : null}
                              {row.status !== 'RECONCILED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `itc-${row.id}`}
                                  onClick={() => void act(`/supply-plus/itc-reconciliation/${row.id}/status`, `itc-${row.id}`, { status: 'RECONCILED' }, 'PATCH')}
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

              <Can anyOf="supplyplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New ITC reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="ITC period" value={itcForm.period} onChange={(e) => setItcForm({ ...itcForm, period: e.target.value })} />
                      <Input label="Books tax (INR)" value={itcForm.booksTaxInr} onChange={(e) => setItcForm({ ...itcForm, booksTaxInr: e.target.value })} />
                      <Input label="Portal tax (INR)" value={itcForm.portalTaxInr} onChange={(e) => setItcForm({ ...itcForm, portalTaxInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'itc' || !itcForm.period.trim() || !itcForm.booksTaxInr.trim() || !itcForm.portalTaxInr.trim()}
                        onClick={() => void createItc()}
                      >
                        Create ITC record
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
