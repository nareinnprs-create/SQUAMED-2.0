'use client';

import { useCallback, useEffect, useState } from 'react';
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
import { PatientField, SearchableDrugSelect, SearchableStockSelect, useDrugOptions, useStockOptions } from './Pickers';
import { SatelliteStockPanel } from './SatelliteStockPanel';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function PharmacyIndiaPanel({ apiFetch, tab }: { apiFetch: ApiFetch; tab: string }) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const stockOptions = useStockOptions(apiFetch);
  const drugOptions = useDrugOptions(apiFetch);

  // OPD counter
  const [sales, setSales] = useState<Row[]>([]);
  const [returns, setReturns] = useState<Row[]>([]);
  const [shifts, setShifts] = useState<Row[]>([]);
  const [saleForm, setSaleForm] = useState({
    counterName: 'MAIN',
    patientId: '',
    patientName: '',
    phone: '',
    saleType: 'OTC',
    prescriptionNumber: '',
    prescriberName: '',
    prescriberRegNo: '',
    paymentMethod: 'CASH',
    paidAmount: '',
    discount: '',
    notes: '',
  });
  const [saleLines, setSaleLines] = useState<Array<{ stockId: string; barcode: string; quantity: string; unitPrice: string }>>([
    { stockId: '', barcode: '', quantity: '1', unitPrice: '' },
  ]);
  const [lastReceiptId, setLastReceiptId] = useState<string | null>(null);
  const [shiftOpenForm, setShiftOpenForm] = useState({ counterName: 'MAIN', openingFloat: '0' });
  const [closeShiftId, setCloseShiftId] = useState<string | null>(null);
  const [closeCounted, setCloseCounted] = useState('');
  const [returnForm, setReturnForm] = useState({ saleId: '', lineId: '', quantity: '', reason: '', refundMethod: 'CASH' });
  const [patientHasRxDispense, setPatientHasRxDispense] = useState(false);

  useEffect(() => {
    if (!saleForm.patientId) {
      setPatientHasRxDispense(false);
      return;
    }
    let cancelled = false;
    void apiFetch<Row[]>(`/pharmacy/dispensations?patientId=${encodeURIComponent(saleForm.patientId)}`)
      .then((rows) => {
        if (cancelled) return;
        setPatientHasRxDispense(asArray(rows).some((row) => Boolean(row.prescriptionId)));
      })
      .catch(() => {
        if (!cancelled) setPatientHasRxDispense(false);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, saleForm.patientId]);

  // Regulatory
  const [licences, setLicences] = useState<Row[]>([]);
  const [compliance, setCompliance] = useState<Row | null>(null);
  const [recalls, setRecalls] = useState<Row[]>([]);
  const [creditTerms, setCreditTerms] = useState<Row[]>([]);
  const [vendors, setVendors] = useState<Row[]>([]);
  const [licenceForm, setLicenceForm] = useState({
    licenceType: 'RETAIL_20B_20C',
    licenceNumber: '',
    issuedBy: 'State Drugs Controller',
    premisesAddress: '',
    premisesType: 'HOSPITAL_PHARMACY',
    pharmacistName: '',
    pharmacistRegNo: '',
    validFrom: '',
    validTo: '',
  });
  const [recallForm, setRecallForm] = useState({ stockId: '', recallType: 'EXPIRY_RETURN', quantity: '', reason: '' });
  const [creditForm, setCreditForm] = useState({ vendorId: '', creditDays: '30', creditLimit: '0', consignment: false, settlementTerms: '' });

  // Ward bins
  const [statement, setStatement] = useState<Row | null>(null);
  const [transferForm, setTransferForm] = useState({ stockId: '', toWard: '', toBinCode: '', quantity: '', reason: '' });

  // Substitution approvals
  const [approvals, setApprovals] = useState<Row[]>([]);
  const [subForm, setSubForm] = useState({ patientId: '', fromDrugId: '', toDrugId: '', reason: '', notes: '' });

  const load = useCallback(async () => {
    try {
      if (tab === 'OPD retail sale' || tab === 'OPD counter') {
        const [s, r, sh] = await Promise.all([
          apiFetch<Row[]>('/pharmacy/opd-sales').catch(() => []),
          apiFetch<Row[]>('/pharmacy/opd-sales/returns').catch(() => []),
          apiFetch<Row[]>('/pharmacy/opd-shifts').catch(() => []),
        ]);
        setSales(asArray(s));
        setReturns(asArray(r));
        setShifts(asArray(sh));
      }
      if (tab === 'Regulatory') {
        const [l, c, rc, ct, v] = await Promise.all([
          apiFetch<Row[]>('/pharmacy/regulatory/licences').catch(() => []),
          apiFetch<Row>('/pharmacy/regulatory/licences/compliance').catch(() => null),
          apiFetch<Row[]>('/pharmacy/regulatory/recalls').catch(() => []),
          apiFetch<Row[]>('/pharmacy/regulatory/credit-terms').catch(() => []),
          apiFetch<Row[]>('/ops/procurement/vendors').catch(() => []),
        ]);
        setLicences(asArray(l));
        setCompliance(c && typeof c === 'object' && !Array.isArray(c) ? (c as Row) : null);
        setRecalls(asArray(rc));
        setCreditTerms(asArray(ct));
        setVendors(asArray(v));
      }
      if (tab === 'Ward bins') {
        const st = await apiFetch<Row>('/pharmacy/stock/statement').catch(() => null);
        setStatement(st && typeof st === 'object' && !Array.isArray(st) ? (st as Row) : null);
      }
      if (tab === 'Substitution approvals') {
        setApprovals(asArray(await apiFetch<Row[]>('/pharmacy/substitution-approvals')));
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load pharmacy data');
    }
  }, [apiFetch, tab]);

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

  async function createSale() {
    const lines = saleLines
      .filter((l) => l.stockId && Number(l.quantity) > 0)
      .map((l) => ({
        stockId: l.stockId,
        barcode: l.barcode.trim() || undefined,
        quantity: Number(l.quantity),
        unitPrice: l.unitPrice.trim() === '' ? undefined : Number(l.unitPrice),
      }));
    if (lines.length === 0) {
      setError('Select at least one stock batch and quantity.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const sale = await apiFetch<Row>('/pharmacy/opd-sales', {
        method: 'POST',
        body: JSON.stringify({
          counterName: saleForm.counterName.trim() || 'MAIN',
          patientId: saleForm.patientId || undefined,
          patientName: saleForm.patientName.trim() || undefined,
          phone: saleForm.phone.trim() || undefined,
          saleType: saleForm.saleType,
          prescriptionNumber: saleForm.prescriptionNumber.trim() || undefined,
          prescriberName: saleForm.prescriberName.trim() || undefined,
          prescriberRegNo: saleForm.prescriberRegNo.trim() || undefined,
          paymentMethod: saleForm.paymentMethod,
          paidAmount: saleForm.paidAmount.trim() === '' ? undefined : Number(saleForm.paidAmount),
          discount: saleForm.discount.trim() === '' ? undefined : Number(saleForm.discount),
          notes: saleForm.notes.trim() || undefined,
          lines,
        }),
      });
      setLastReceiptId(String(sale.id));
      setSaleLines([{ stockId: '', barcode: '', quantity: '1', unitPrice: '' }]);
      setNotice(`OPD sale ${String(sale.receiptNumber)} recorded`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create OPD sale');
    } finally {
      setBusy(false);
    }
  }

  if (tab === 'Satellite stock') {
    return <SatelliteStockPanel apiFetch={apiFetch} />;
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{tab}</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'OPD retail sale' || tab === 'OPD counter' ? (
        <Stack gap={14}>
          <Can anyOf="pharmacy:write:opd_sale">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Counter shift</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 160 }}>
                  <Input label="Counter" value={shiftOpenForm.counterName} onChange={(e) => setShiftOpenForm({ ...shiftOpenForm, counterName: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Opening float" type="number" value={shiftOpenForm.openingFloat} onChange={(e) => setShiftOpenForm({ ...shiftOpenForm, openingFloat: e.target.value })} />
                </div>
                <Button size="sm" variant="outline" loading={busy} onClick={() => void run(() => apiFetch('/pharmacy/opd-shifts/open', { method: 'POST', body: JSON.stringify({ counterName: shiftOpenForm.counterName.trim(), openingFloat: Number(shiftOpenForm.openingFloat || '0') }) }), 'Counter shift opened')}>
                  Open shift
                </Button>
              </div>
            </Stack>
          </Can>

          <Can anyOf="pharmacy:write:opd_sale">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>New OPD retail sale (walk-in / no prescription dispense)</div>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                For prescribed medicines dispensed against a prescription, use the Dispensing tab so the charge posts to billing.
              </span>
              {patientHasRxDispense ? (
                <StatusIndicator
                  tone="warning"
                  label="This patient already has a prescription dispense. Use the Dispensing tab for prescribed medicines; OPD retail sale is disabled to avoid a duplicate charge."
                />
              ) : null}
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 260 }}>
                  <PatientField apiFetch={apiFetch} label="Patient (optional for billing link)" value={saleForm.patientId} onChange={(id) => setSaleForm({ ...saleForm, patientId: id })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Patient name" value={saleForm.patientName} onChange={(e) => setSaleForm({ ...saleForm, patientName: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Phone" value={saleForm.phone} onChange={(e) => setSaleForm({ ...saleForm, phone: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Select label="Counter" value={saleForm.counterName} onChange={(e) => setSaleForm({ ...saleForm, counterName: e.target.value })}>
                    {['MAIN', 'OPD-1', 'OPD-2', 'IPD'].map((c) => (
                      <option key={c} value={c}>{c}</option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 130 }}>
                  <Select label="Sale type" value={saleForm.saleType} onChange={(e) => setSaleForm({ ...saleForm, saleType: e.target.value })}>
                    <option value="OTC">OTC</option>
                    <option value="PRESCRIPTION">Prescription</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Select label="Payment" value={saleForm.paymentMethod} onChange={(e) => setSaleForm({ ...saleForm, paymentMethod: e.target.value })}>
                    {['CASH', 'CARD', 'UPI', 'CHEQUE', 'DD', 'CREDIT', 'WALLET'].map((m) => (
                      <option key={m} value={m}>{m}</option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 120 }}>
                  <Input label="Paid amount" type="number" value={saleForm.paidAmount} onChange={(e) => setSaleForm({ ...saleForm, paidAmount: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Discount" type="number" value={saleForm.discount} onChange={(e) => setSaleForm({ ...saleForm, discount: e.target.value })} />
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 170 }}>
                  <Input label="Prescription no." value={saleForm.prescriptionNumber} onChange={(e) => setSaleForm({ ...saleForm, prescriptionNumber: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Prescriber" value={saleForm.prescriberName} onChange={(e) => setSaleForm({ ...saleForm, prescriberName: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Prescriber reg no." value={saleForm.prescriberRegNo} onChange={(e) => setSaleForm({ ...saleForm, prescriberRegNo: e.target.value })} />
                </div>
              </div>
              {saleLines.map((line, index) => (
                <div key={index} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', border: '1px solid var(--sq-border)', borderRadius: 8, padding: 8 }}>
                  <div style={{ width: 260 }}>
                    <SearchableStockSelect
                      label={`Line ${index + 1} stock`}
                      options={stockOptions}
                      value={line.stockId}
                      onChange={(id) => {
                        const next = [...saleLines];
                        next[index] = { ...next[index], stockId: id };
                        setSaleLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Barcode (required if batch has one)"
                      value={line.barcode}
                      onChange={(e) => {
                        const next = [...saleLines];
                        next[index] = { ...next[index], barcode: e.target.value };
                        setSaleLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 90 }}>
                    <Input
                      label="Qty"
                      type="number"
                      value={line.quantity}
                      onChange={(e) => {
                        const next = [...saleLines];
                        next[index] = { ...next[index], quantity: e.target.value };
                        setSaleLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="Unit price"
                      type="number"
                      value={line.unitPrice}
                      onChange={(e) => {
                        const next = [...saleLines];
                        next[index] = { ...next[index], unitPrice: e.target.value };
                        setSaleLines(next);
                      }}
                    />
                  </div>
                  {saleLines.length > 1 ? (
                    <Button size="sm" variant="ghost" onClick={() => setSaleLines(saleLines.filter((_, i) => i !== index))}>
                      Remove
                    </Button>
                  ) : null}
                </div>
              ))}
              <div style={{ display: 'flex', gap: 8 }}>
                <Button size="sm" variant="outline" onClick={() => setSaleLines([...saleLines, { stockId: '', barcode: '', quantity: '1', unitPrice: '' }])}>
                  Add line
                </Button>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={patientHasRxDispense}
                  onClick={() => void createSale()}
                >
                  Complete sale
                </Button>
              </div>
              {lastReceiptId ? (
                <a href={`/pharmacy/print/opd-receipt/${lastReceiptId}`} target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
                  Print thermal receipt
                </a>
              ) : null}
            </Stack>
          </Can>

          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Receipt</TableHead>
                <TableHead>Counter</TableHead>
                <TableHead>Patient</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>Payment</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {sales.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No OPD sales yet.</TableCell>
                </TableRow>
              ) : null}
              {sales.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.receiptNumber}</TableCell>
                  <TableCell>{s.counterName}</TableCell>
                  <TableCell>{s.patientName ?? (s.patientId ? String(s.patientId).slice(0, 8) : '-')}</TableCell>
                  <TableCell>{formatInr(s.totalAmount)}</TableCell>
                  <TableCell>{s.paymentMethod}</TableCell>
                  <TableCell><Badge variant={s.status === 'COMPLETED' ? 'success' : s.status === 'RETURNED' ? 'critical' : 'warning'}>{s.status}</Badge></TableCell>
                  <TableCell>
                    <a href={`/pharmacy/print/opd-receipt/${s.id}`} target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
                      Print
                    </a>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <Can anyOf="pharmacy:write:opd_sale">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>OPD sale return</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 220 }}>
                  <Select label="Sale" value={returnForm.saleId} onChange={(e) => setReturnForm({ ...returnForm, saleId: e.target.value, lineId: '' })}>
                    <option value="">Select sale receipt</option>
                    {sales.map((s) => (
                      <option key={s.id} value={s.id}>{s.receiptNumber} - {formatInr(s.totalAmount)}</option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 220 }}>
                  <Select label="Line (optional for full return)" value={returnForm.lineId} onChange={(e) => setReturnForm({ ...returnForm, lineId: e.target.value })}>
                    <option value="">All remaining lines</option>
                    {asArray(sales.find((s) => s.id === returnForm.saleId)?.lines).map((l) => (
                      <option key={l.id} value={l.id}>{l.drugName} x{l.quantity - l.returnedQuantity}</option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 90 }}>
                  <Input label="Qty" type="number" value={returnForm.quantity} onChange={(e) => setReturnForm({ ...returnForm, quantity: e.target.value })} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label="Reason" value={returnForm.reason} onChange={(e) => setReturnForm({ ...returnForm, reason: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Select label="Refund" value={returnForm.refundMethod} onChange={(e) => setReturnForm({ ...returnForm, refundMethod: e.target.value })}>
                    {['CASH', 'CARD', 'UPI'].map((m) => <option key={m} value={m}>{m}</option>)}
                  </Select>
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!returnForm.saleId || !returnForm.reason.trim()}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/opd-sales/returns', {
                          method: 'POST',
                          body: JSON.stringify({
                            saleId: returnForm.saleId,
                            lineId: returnForm.lineId || undefined,
                            quantity: returnForm.quantity.trim() ? Number(returnForm.quantity) : undefined,
                            reason: returnForm.reason.trim(),
                            refundMethod: returnForm.refundMethod,
                          }),
                        }),
                      'OPD sale return recorded',
                    )
                  }
                >
                  Process return
                </Button>
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Return</TableHead>
                    <TableHead>Sale</TableHead>
                    <TableHead>Refund</TableHead>
                    <TableHead>Reason</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {returns.length === 0 ? <TableRow><TableCell colSpan={4}>No returns.</TableCell></TableRow> : null}
                  {returns.map((r) => (
                    <TableRow key={r.id}>
                      <TableCell>{r.returnNumber}</TableCell>
                      <TableCell>{r.saleReceiptNumber ?? String(r.saleId).slice(0, 8)}</TableCell>
                      <TableCell>{formatInr(r.refundAmount)}</TableCell>
                      <TableCell>{r.reason}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Stack>
          </Can>

          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Shift</TableHead>
                <TableHead>Counter</TableHead>
                <TableHead>Collected (Cash/Card/UPI)</TableHead>
                <TableHead>Refunds</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Handoff</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {shifts.map((sh) => (
                <TableRow key={sh.id}>
                  <TableCell>{String(sh.id).slice(0, 8)}</TableCell>
                  <TableCell>{sh.counterName}</TableCell>
                  <TableCell>{formatInr(sh.cashCollected)} / {formatInr(sh.cardCollected)} / {formatInr(sh.upiCollected)}</TableCell>
                  <TableCell>{formatInr(sh.refunds)}</TableCell>
                  <TableCell><Badge variant={sh.status === 'OPEN' ? 'information' : 'neutral'}>{sh.status}</Badge></TableCell>
                  <TableCell>{sh.billingHandoffRef ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:write:opd_sale">
                      {sh.status === 'OPEN' ? (
                        closeShiftId === sh.id ? (
                          <div style={{ display: 'flex', gap: 6, alignItems: 'flex-end' }}>
                            <div style={{ width: 110 }}>
                              <Input label="Counted cash" type="number" value={closeCounted} onChange={(e) => setCloseCounted(e.target.value)} />
                            </div>
                            <Button
                              size="sm"
                              loading={busy}
                              onClick={() =>
                                void run(
                                  () =>
                                    apiFetch(`/pharmacy/opd-shifts/${sh.id}/close`, {
                                      method: 'POST',
                                      body: JSON.stringify({ countedCash: closeCounted.trim() === '' ? undefined : Number(closeCounted) }),
                                    }),
                                  'Shift closed and handed off to billing cashier',
                                ).then(() => {
                                  setCloseShiftId(null);
                                  setCloseCounted('');
                                })
                              }
                            >
                              Confirm close
                            </Button>
                          </div>
                        ) : (
                          <Button size="sm" variant="outline" onClick={() => { setCloseShiftId(String(sh.id)); setCloseCounted(''); }}>
                            Close shift
                          </Button>
                        )
                      ) : (
                        '-'
                      )}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Regulatory' ? (
        <Stack gap={14}>
          {compliance ? (
            <StatusIndicator
              tone={compliance.compliant ? 'success' : 'critical'}
              label={`Drug licence compliance: ${String(compliance.status)} (${compliance.activeLicences} active, ${compliance.expiringWithin30Days} expiring within 30 days)`}
            />
          ) : null}
          <Can anyOf="pharmacy:manage:regulatory">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Add drug licence / premises compliance</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 160 }}>
                  <Select label="Licence type" value={licenceForm.licenceType} onChange={(e) => setLicenceForm({ ...licenceForm, licenceType: e.target.value })}>
                    {['RETAIL_20B_20C', 'WHOLESALE_20B_21B', 'HOSPITAL_20B_20C', 'NDPS'].map((t) => <option key={t} value={t}>{t}</option>)}
                  </Select>
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Licence number" value={licenceForm.licenceNumber} onChange={(e) => setLicenceForm({ ...licenceForm, licenceNumber: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Issued by" value={licenceForm.issuedBy} onChange={(e) => setLicenceForm({ ...licenceForm, issuedBy: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Valid from" type="date" value={licenceForm.validFrom} onChange={(e) => setLicenceForm({ ...licenceForm, validFrom: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Valid to" type="date" value={licenceForm.validTo} onChange={(e) => setLicenceForm({ ...licenceForm, validTo: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Pharmacist" value={licenceForm.pharmacistName} onChange={(e) => setLicenceForm({ ...licenceForm, pharmacistName: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Pharmacist reg no." value={licenceForm.pharmacistRegNo} onChange={(e) => setLicenceForm({ ...licenceForm, pharmacistRegNo: e.target.value })} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label="Premises address" value={licenceForm.premisesAddress} onChange={(e) => setLicenceForm({ ...licenceForm, premisesAddress: e.target.value })} />
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!licenceForm.licenceNumber.trim() || !licenceForm.validFrom || !licenceForm.validTo}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/regulatory/licences', {
                          method: 'POST',
                          body: JSON.stringify({
                            licenceType: licenceForm.licenceType,
                            licenceNumber: licenceForm.licenceNumber.trim(),
                            issuedBy: licenceForm.issuedBy.trim() || undefined,
                            premisesAddress: licenceForm.premisesAddress.trim() || undefined,
                            premisesType: licenceForm.premisesType,
                            pharmacistName: licenceForm.pharmacistName.trim() || undefined,
                            pharmacistRegNo: licenceForm.pharmacistRegNo.trim() || undefined,
                            validFrom: licenceForm.validFrom,
                            validTo: licenceForm.validTo,
                          }),
                        }),
                      'Drug licence saved',
                    )
                  }
                >
                  Add licence
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Licence</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Premises / Pharmacist</TableHead>
                <TableHead>Validity</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {licences.map((l) => (
                <TableRow key={l.id}>
                  <TableCell>{l.licenceNumber}</TableCell>
                  <TableCell>{l.licenceType}</TableCell>
                  <TableCell>{[l.premisesAddress, l.pharmacistName, l.pharmacistRegNo].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{l.validFrom} to {l.validTo}</TableCell>
                  <TableCell><Badge variant={l.validNow ? 'success' : 'critical'}>{l.validNow ? 'VALID' : l.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:manage:regulatory">
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busy}
                        onClick={() =>
                          void run(
                            () => apiFetch(`/pharmacy/regulatory/licences/${l.id}/status?status=${l.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE'}`, { method: 'POST', body: '{}' }),
                            'Licence status updated',
                          )
                        }
                      >
                        {l.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          <Can anyOf="pharmacy:manage:regulatory">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Expiry return / distributor return / recall</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 260 }}>
                  <SearchableStockSelect
                    label="Stock batch"
                    options={stockOptions}
                    value={recallForm.stockId}
                    onChange={(id) => setRecallForm({ ...recallForm, stockId: id })}
                  />
                </div>
                <div style={{ width: 160 }}>
                  <Select label="Type" value={recallForm.recallType} onChange={(e) => setRecallForm({ ...recallForm, recallType: e.target.value })}>
                    {['EXPIRY_RETURN', 'DISTRIBUTOR_RETURN', 'RECALL', 'DAMAGED'].map((t) => <option key={t} value={t}>{t}</option>)}
                  </Select>
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Qty (blank=all)" type="number" value={recallForm.quantity} onChange={(e) => setRecallForm({ ...recallForm, quantity: e.target.value })} />
                </div>
                <div style={{ width: 240 }}>
                  <Input label="Reason" value={recallForm.reason} onChange={(e) => setRecallForm({ ...recallForm, reason: e.target.value })} />
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!recallForm.stockId}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/regulatory/recalls', {
                          method: 'POST',
                          body: JSON.stringify({
                            stockId: recallForm.stockId,
                            recallType: recallForm.recallType,
                            quantity: recallForm.quantity.trim() ? Number(recallForm.quantity) : undefined,
                            reason: recallForm.reason.trim() || undefined,
                          }),
                        }),
                      'Return / recall recorded and stock adjusted',
                    )
                  }
                >
                  Record return / recall
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Recall</TableHead>
                <TableHead>Drug / Batch</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Qty / Credit value</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {recalls.map((r) => (
                <TableRow key={r.id}>
                  <TableCell>{r.recallNumber}</TableCell>
                  <TableCell>{r.drugName} ({r.batchNumber ?? '-'})</TableCell>
                  <TableCell>{r.recallType}</TableCell>
                  <TableCell>{r.quantity} / {formatInr(r.creditNoteValue)}</TableCell>
                  <TableCell><Badge variant={r.status === 'COMPLETED' ? 'success' : r.status === 'DISPATCHED' ? 'information' : 'warning'}>{r.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:manage:regulatory">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {r.status === 'INITIATED' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/regulatory/recalls/${r.id}/dispatch`, { method: 'POST', body: '{}' }), 'Return dispatched')}>
                            Dispatch
                          </Button>
                        ) : null}
                        {r.status !== 'COMPLETED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/regulatory/recalls/${r.id}/complete`, { method: 'POST', body: JSON.stringify({}) }), 'Return completed')}>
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

          <Can anyOf="pharmacy:manage:regulatory">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Distributor credit terms / consignment</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 220 }}>
                  <Select label="Distributor / vendor" value={creditForm.vendorId} onChange={(e) => setCreditForm({ ...creditForm, vendorId: e.target.value })}>
                    <option value="">Select vendor</option>
                    {vendors.map((v) => <option key={v.id} value={v.id}>{v.name} ({v.code})</option>)}
                  </Select>
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Credit days" type="number" value={creditForm.creditDays} onChange={(e) => setCreditForm({ ...creditForm, creditDays: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Credit limit" type="number" value={creditForm.creditLimit} onChange={(e) => setCreditForm({ ...creditForm, creditLimit: e.target.value })} />
                </div>
                <div style={{ width: 240 }}>
                  <Input label="Settlement terms" value={creditForm.settlementTerms} onChange={(e) => setCreditForm({ ...creditForm, settlementTerms: e.target.value })} />
                </div>
                <label style={{ fontSize: 13, display: 'flex', gap: 6, alignItems: 'center' }}>
                  <input type="checkbox" checked={creditForm.consignment} onChange={(e) => setCreditForm({ ...creditForm, consignment: e.target.checked })} />
                  Consignment stock
                </label>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!creditForm.vendorId}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/regulatory/credit-terms', {
                          method: 'POST',
                          body: JSON.stringify({
                            vendorId: creditForm.vendorId,
                            creditDays: Number(creditForm.creditDays || '30'),
                            creditLimit: Number(creditForm.creditLimit || '0'),
                            consignment: creditForm.consignment,
                            settlementTerms: creditForm.settlementTerms.trim() || undefined,
                          }),
                        }),
                      'Credit terms saved',
                    )
                  }
                >
                  Save credit terms
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Vendor</TableHead>
                <TableHead>Credit days</TableHead>
                <TableHead>Credit limit</TableHead>
                <TableHead>Consignment</TableHead>
                <TableHead>Active</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {creditTerms.map((c) => (
                <TableRow key={c.id}>
                  <TableCell>{vendors.find((v) => v.id === c.vendorId)?.name ?? String(c.vendorId).slice(0, 8)}</TableCell>
                  <TableCell>{c.creditDays}</TableCell>
                  <TableCell>{formatInr(c.creditLimit)}</TableCell>
                  <TableCell><Badge variant={c.consignment ? 'information' : 'neutral'}>{c.consignment ? 'CONSIGNMENT' : 'OUTRIGHT'}</Badge></TableCell>
                  <TableCell>{c.active ? 'Yes' : 'No'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Ward bins' ? (
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <a href="/pharmacy/print/stock-statement" target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
              Print stock statement
            </a>
            {statement ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                {String(statement.totalItems)} batches, {String(statement.totalQuantity)} units, value {formatInr(statement.totalValue)}
              </span>
            ) : null}
          </div>
          <Can anyOf="pharmacy:write:stock">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Bin / ward stock transfer</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 280 }}>
                  <SearchableStockSelect
                    label="Source stock"
                    options={stockOptions}
                    value={transferForm.stockId}
                    onChange={(id) => setTransferForm({ ...transferForm, stockId: id })}
                  />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="To ward (blank=central)" value={transferForm.toWard} onChange={(e) => setTransferForm({ ...transferForm, toWard: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="To bin" value={transferForm.toBinCode} onChange={(e) => setTransferForm({ ...transferForm, toBinCode: e.target.value })} />
                </div>
                <div style={{ width: 90 }}>
                  <Input label="Qty" type="number" value={transferForm.quantity} onChange={(e) => setTransferForm({ ...transferForm, quantity: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Reason" value={transferForm.reason} onChange={(e) => setTransferForm({ ...transferForm, reason: e.target.value })} />
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!transferForm.stockId || !transferForm.quantity}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/stock/transfer', {
                          method: 'POST',
                          body: JSON.stringify({
                            stockId: transferForm.stockId,
                            toWard: transferForm.toWard.trim() || undefined,
                            toBinCode: transferForm.toBinCode.trim() || undefined,
                            quantity: Number(transferForm.quantity),
                            reason: transferForm.reason.trim() || undefined,
                          }),
                        }),
                      'Bin balances rebalanced',
                    )
                  }
                >
                  Transfer stock
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Drug</TableHead>
                <TableHead>Batch</TableHead>
                <TableHead>Ward / Bin</TableHead>
                <TableHead>On hand</TableHead>
                <TableHead>Value</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stockOptions.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.drugName}</TableCell>
                  <TableCell>{s.batchNumber ?? '-'}</TableCell>
                  <TableCell>{s.ward ? `${s.ward} / ${s.binCode ?? '-'}` : 'Central store'}</TableCell>
                  <TableCell>{s.quantityOnHand}</TableCell>
                  <TableCell>{formatInr((s.unitPrice ?? 0) * s.quantityOnHand)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Substitution approvals' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600 }}>Request Jan Aushadhi / generic substitution</div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 260 }}>
                  <PatientField apiFetch={apiFetch} label="Patient" value={subForm.patientId} onChange={(id) => setSubForm({ ...subForm, patientId: id })} />
                </div>
                <div style={{ width: 260 }}>
                  <SearchableDrugSelect label="From branded drug" options={drugOptions} value={subForm.fromDrugId} onChange={(id) => setSubForm({ ...subForm, fromDrugId: id })} />
                </div>
                <div style={{ width: 260 }}>
                  <SearchableDrugSelect label="To generic / Jan Aushadhi" options={drugOptions} value={subForm.toDrugId} onChange={(id) => setSubForm({ ...subForm, toDrugId: id })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Reason" value={subForm.reason} onChange={(e) => setSubForm({ ...subForm, reason: e.target.value })} />
                </div>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={!subForm.patientId || !subForm.fromDrugId || !subForm.toDrugId}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch('/pharmacy/substitution-approvals', {
                          method: 'POST',
                          body: JSON.stringify({
                            patientId: subForm.patientId,
                            fromDrugId: subForm.fromDrugId,
                            toDrugId: subForm.toDrugId,
                            reason: subForm.reason.trim() || undefined,
                          }),
                        }),
                      'Substitution approval requested',
                    )
                  }
                >
                  Request approval
                </Button>
              </div>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>From</TableHead>
                <TableHead>To</TableHead>
                <TableHead>Jan Aushadhi</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {approvals.length === 0 ? <TableRow><TableCell colSpan={6}>No substitution approvals.</TableCell></TableRow> : null}
              {approvals.map((a) => (
                <TableRow key={a.id}>
                  <TableCell>{String(a.patientId).slice(0, 8)}</TableCell>
                  <TableCell>{a.fromDrugName}</TableCell>
                  <TableCell>{a.toDrugName}</TableCell>
                  <TableCell><Badge variant={a.isJanAushadhi ? 'success' : 'neutral'}>{a.isJanAushadhi ? 'JAN AUSHADHI' : 'GENERIC'}</Badge></TableCell>
                  <TableCell><Badge variant={a.status === 'APPROVED' ? 'success' : a.status === 'REJECTED' ? 'critical' : 'warning'}>{a.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:approve:substitution">
                      {a.status === 'PENDING' ? (
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/substitution-approvals/${a.id}/decision`, { method: 'POST', body: JSON.stringify({ decision: 'APPROVED' }) }), 'Substitution approved')}>
                            Approve
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/substitution-approvals/${a.id}/decision`, { method: 'POST', body: JSON.stringify({ decision: 'REJECTED' }) }), 'Substitution rejected')}>
                            Reject
                          </Button>
                        </div>
                      ) : (
                        '-'
                      )}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
