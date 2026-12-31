'use client';

import { statusLabel } from '@/lib/labels';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { AdmissionPicker, PatientField, PrescriptionPicker, SearchableDrugSelect, useDrugOptions } from './Pickers';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function PharmacyDepthPanel({ apiFetch, tab }: { apiFetch: ApiFetch; tab: string }) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const drugOptions = useDrugOptions(apiFetch);

  const [ipdOrders, setIpdOrders] = useState<Row[]>([]);
  const [ivList, setIvList] = useState<Row[]>([]);
  const [ndps, setNdps] = useState<Row[]>([]);
  const [cold, setCold] = useState<Row[]>([]);
  const [rules, setRules] = useState<Row[]>([]);
  const [proposals, setProposals] = useState<Row[]>([]);
  const [subs, setSubs] = useState<Row[]>([]);
  const [audits, setAudits] = useState<Row[]>([]);
  const [consumption, setConsumption] = useState<Row[]>([]);
  const [expiryRisk, setExpiryRisk] = useState<Row | null>(null);
  const [suggestions, setSuggestions] = useState<Row[]>([]);
  const [vendorPerf, setVendorPerf] = useState<Row[]>([]);

  const [ipdForm, setIpdForm] = useState({
    admissionId: '',
    patientId: '',
    drugId: '',
    drugName: '',
    dose: '',
    route: '',
    frequency: '',
    quantity: '1',
    notes: '',
    ward: '',
    binCode: '',
    prescriptionNumber: '',
    prescriberName: '',
    prescriberRegNo: '',
  });
  const [ivForm, setIvForm] = useState({ patientId: '', admissionId: '', baseFluid: '', volumeMl: '100', additives: '', diluent: '', rateMlHr: '', beyondUseAt: '', notes: '' });
  const [ndpsForm, setNdpsForm] = useState({ drugName: '', batchNumber: '', transactionType: 'RECEIPT', quantity: '', patientId: '', prescriber: '', witnessName: '', referenceNumber: '', notes: '' });
  const [coldForm, setColdForm] = useState({ location: '', equipmentName: '', temperatureC: '', minC: '2', maxC: '8', humidityPct: '', correctiveAction: '', notes: '' });
  const [ruleForm, setRuleForm] = useState({ drugName: '', drugId: '', stockId: '', thresholdQty: '', reorderQty: '', leadDays: '3', notes: '' });
  const [subForm, setSubForm] = useState({ fromDrugName: '', toDrugName: '', reason: '', notes: '' });
  const [auditForm, setAuditForm] = useState({ prescriptionId: '', patientId: '', auditType: 'CLINICAL', severity: 'MEDIUM', finding: '', recommendation: '' });

  const load = useCallback(async () => {
    try {
      if (tab === 'IPD orders') setIpdOrders(asArray(await apiFetch<Row[]>('/pharmacy/ipd-orders')));
      if (tab === 'IV admixtures') setIvList(asArray(await apiFetch<Row[]>('/pharmacy/iv-admixtures')));
      if (tab === 'NDPS register') setNdps(asArray(await apiFetch<Row[]>('/pharmacy/ndps-register')));
      if (tab === 'Cold chain') setCold(asArray(await apiFetch<Row[]>('/pharmacy/cold-chain')));
      if (tab === 'Auto-reorder') {
        const [r, p] = await Promise.all([
          apiFetch<Row[]>('/pharmacy/auto-reorder/rules'),
          apiFetch<Row[]>('/pharmacy/reorder-proposals'),
        ]);
        setRules(asArray(r));
        setProposals(asArray(p));
      }
      if (tab === 'Substitution') setSubs(asArray(await apiFetch<Row[]>('/pharmacy/substitution-rules')));
      if (tab === 'Rx audit') setAudits(asArray(await apiFetch<Row[]>('/pharmacy/prescription-audits')));
      if (tab === 'Analytics') {
        const [c, e, s, v] = await Promise.all([
          apiFetch<Row[]>('/pharmacy/analytics/consumption'),
          apiFetch<Row>('/pharmacy/analytics/expiry-risk'),
          apiFetch<Row[]>('/pharmacy/analytics/auto-reorder-suggestions'),
          apiFetch<Row[]>('/pharmacy/analytics/vendor-performance'),
        ]);
        setConsumption(asArray(c));
        setExpiryRisk(e && typeof e === 'object' && !Array.isArray(e) ? e : null);
        setSuggestions(asArray(s));
        setVendorPerf(asArray(v));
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

      {tab === 'IPD orders' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 260 }}>
                <PatientField
                  apiFetch={apiFetch}
                  label="Patient"
                  value={ipdForm.patientId}
                  onChange={(id) => setIpdForm({ ...ipdForm, patientId: id })}
                />
              </div>
              <div style={{ width: 260 }}>
                <AdmissionPicker
                  apiFetch={apiFetch}
                  label="Admission"
                  value={ipdForm.admissionId}
                  patientId={ipdForm.patientId || undefined}
                  onChange={(id) => setIpdForm({ ...ipdForm, admissionId: id })}
                />
              </div>
              <div style={{ width: 240 }}>
                <SearchableDrugSelect
                  label="Drug"
                  options={drugOptions}
                  value={ipdForm.drugId}
                  onChange={(id) => {
                    const drug = drugOptions.find((d) => d.id === id);
                    setIpdForm({ ...ipdForm, drugId: id, drugName: drug?.name ?? ipdForm.drugName });
                  }}
                />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Ward (optional)" value={ipdForm.ward ?? ''} onChange={(e) => setIpdForm({ ...ipdForm, ward: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Bin (optional)" value={ipdForm.binCode ?? ''} onChange={(e) => setIpdForm({ ...ipdForm, binCode: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input
                  label="Prescription no."
                  value={ipdForm.prescriptionNumber ?? ''}
                  onChange={(e) => setIpdForm({ ...ipdForm, prescriptionNumber: e.target.value })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input
                  label="Prescriber"
                  value={ipdForm.prescriberName ?? ''}
                  onChange={(e) => setIpdForm({ ...ipdForm, prescriberName: e.target.value })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input
                  label="Prescriber reg no."
                  value={ipdForm.prescriberRegNo ?? ''}
                  onChange={(e) => setIpdForm({ ...ipdForm, prescriberRegNo: e.target.value })}
                />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Dose" value={ipdForm.dose} onChange={(e) => setIpdForm({ ...ipdForm, dose: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Route" value={ipdForm.route} onChange={(e) => setIpdForm({ ...ipdForm, route: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Frequency" value={ipdForm.frequency} onChange={(e) => setIpdForm({ ...ipdForm, frequency: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="Qty" type="number" value={ipdForm.quantity} onChange={(e) => setIpdForm({ ...ipdForm, quantity: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!ipdForm.admissionId.trim() || !ipdForm.patientId.trim() || !ipdForm.drugName.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/ipd-orders', {
                        method: 'POST',
                        body: JSON.stringify({
                          admissionId: ipdForm.admissionId.trim(),
                          patientId: ipdForm.patientId.trim(),
                          drugId: ipdForm.drugId.trim() || undefined,
                          drugName: ipdForm.drugName.trim(),
                          dose: ipdForm.dose || undefined,
                          route: ipdForm.route || undefined,
                          frequency: ipdForm.frequency || undefined,
                          quantity: Number(ipdForm.quantity) || 1,
                          notes: ipdForm.notes || undefined,
                          ward: ipdForm.ward || undefined,
                          binCode: ipdForm.binCode || undefined,
                          prescriptionNumber: ipdForm.prescriptionNumber || undefined,
                          prescriberName: ipdForm.prescriberName || undefined,
                          prescriberRegNo: ipdForm.prescriberRegNo || undefined,
                        }),
                      }),
                    'IPD order created',
                  )
                }
              >
                Prescribe IPD order
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient / Admission</TableHead>
                <TableHead>Drug</TableHead>
                <TableHead>Dose / Route</TableHead>
                <TableHead>Qty</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {ipdOrders.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No IPD medication orders.</TableCell>
                </TableRow>
              ) : null}
              {ipdOrders.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {String(row.patientId).slice(0, 8)} / {String(row.admissionId).slice(0, 8)}
                  </TableCell>
                  <TableCell>{row.drugName}</TableCell>
                  <TableCell>
                    {[row.dose, row.route, row.frequency].filter(Boolean).join(' / ') || '-'}
                  </TableCell>
                  <TableCell>{row.quantity}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'DISPENSED' ? 'success' : row.status === 'VERIFIED' ? 'information' : row.status === 'CANCELLED' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {row.status === 'PRESCRIBED' ? (
                        <Can anyOf="pharmacy:dispense:prescription">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/ipd-orders/${row.id}/verify`, { method: 'POST', body: '{}' }), 'Order verified')}>
                            Verify
                          </Button>
                        </Can>
                      ) : null}
                      {row.status === 'VERIFIED' ? (
                        <Can anyOf="pharmacy:dispense:prescription">
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/ipd-orders/${row.id}/dispense`, { method: 'POST', body: '{}' }), 'Order dispensed')}>
                            Dispense
                          </Button>
                        </Can>
                      ) : null}
                      {row.status === 'DISPENSED' && !row.billed ? (
                        <Can anyOf="pharmacy:write:stock">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/ipd-orders/${row.id}/bill`, { method: 'POST', body: '{}' }), 'Order charged to billing')}>
                            Bill
                          </Button>
                        </Can>
                      ) : null}
                      {row.status === 'PRESCRIBED' || row.status === 'VERIFIED' ? (
                        <Can anyOf="pharmacy:write:stock">
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/ipd-orders/${row.id}/cancel`, { method: 'POST', body: '{}' }), 'Order cancelled')}>
                            Cancel
                          </Button>
                        </Can>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'IV admixtures' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 260 }}>
                <PatientField apiFetch={apiFetch} label="Patient" value={ivForm.patientId} onChange={(id) => setIvForm({ ...ivForm, patientId: id })} />
              </div>
              <div style={{ width: 260 }}>
                <AdmissionPicker
                  apiFetch={apiFetch}
                  label="Admission (optional)"
                  value={ivForm.admissionId}
                  patientId={ivForm.patientId || undefined}
                  onChange={(id) => setIvForm({ ...ivForm, admissionId: id })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Base fluid" value={ivForm.baseFluid} onChange={(e) => setIvForm({ ...ivForm, baseFluid: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="Volume ml" type="number" value={ivForm.volumeMl} onChange={(e) => setIvForm({ ...ivForm, volumeMl: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Additives" value={ivForm.additives} onChange={(e) => setIvForm({ ...ivForm, additives: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Diluent" value={ivForm.diluent} onChange={(e) => setIvForm({ ...ivForm, diluent: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Rate ml/hr" type="number" value={ivForm.rateMlHr} onChange={(e) => setIvForm({ ...ivForm, rateMlHr: e.target.value })} />
              </div>
              <div style={{ width: 210 }}>
                <Input label="Beyond use" type="datetime-local" value={ivForm.beyondUseAt} onChange={(e) => setIvForm({ ...ivForm, beyondUseAt: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!ivForm.patientId.trim() || !ivForm.baseFluid.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/iv-admixtures', {
                        method: 'POST',
                        body: JSON.stringify({
                          patientId: ivForm.patientId.trim(),
                          admissionId: ivForm.admissionId.trim() || undefined,
                          baseFluid: ivForm.baseFluid.trim(),
                          volumeMl: Number(ivForm.volumeMl) || 100,
                          additives: ivForm.additives || undefined,
                          diluent: ivForm.diluent || undefined,
                          rateMlHr: ivForm.rateMlHr ? Number(ivForm.rateMlHr) : undefined,
                          beyondUseAt: ivForm.beyondUseAt ? new Date(ivForm.beyondUseAt).toISOString() : undefined,
                          notes: ivForm.notes || undefined,
                        }),
                      }),
                    'IV admixture prepared',
                  )
                }
              >
                Prepare IV
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>Base fluid / Volume</TableHead>
                <TableHead>Additives</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {ivList.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No IV admixtures prepared.</TableCell>
                </TableRow>
              ) : null}
              {ivList.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{String(row.patientId).slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.baseFluid} {row.volumeMl}ml
                  </TableCell>
                  <TableCell>{row.additives ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'DISPENSED' ? 'success' : row.status === 'CHECKED' ? 'information' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6 }}>
                      {row.status === 'PREPARED' ? (
                        <Can anyOf="pharmacy:dispense:prescription">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/iv-admixtures/${row.id}/check`, { method: 'POST', body: '{}' }), 'Admixture checked')}>
                            Check
                          </Button>
                        </Can>
                      ) : null}
                      {row.status === 'CHECKED' ? (
                        <Can anyOf="pharmacy:dispense:prescription">
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/iv-admixtures/${row.id}/dispense`, { method: 'POST', body: '{}' }), 'Admixture dispensed')}>
                            Dispense
                          </Button>
                        </Can>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'NDPS register' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Input label="Drug name" value={ndpsForm.drugName} onChange={(e) => setNdpsForm({ ...ndpsForm, drugName: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Batch" value={ndpsForm.batchNumber} onChange={(e) => setNdpsForm({ ...ndpsForm, batchNumber: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Select label="Transaction" value={ndpsForm.transactionType} onChange={(e) => setNdpsForm({ ...ndpsForm, transactionType: e.target.value })}>
                  {['RECEIPT', 'ISSUE', 'RETURN', 'WASTAGE', 'ADJUSTMENT'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 100 }}>
                <Input label="Qty" type="number" value={ndpsForm.quantity} onChange={(e) => setNdpsForm({ ...ndpsForm, quantity: e.target.value })} />
              </div>
              <div style={{ width: 260 }}>
                <PatientField
                  apiFetch={apiFetch}
                  label="Patient (issue)"
                  value={ndpsForm.patientId}
                  onChange={(id) => setNdpsForm({ ...ndpsForm, patientId: id })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Prescriber" value={ndpsForm.prescriber} onChange={(e) => setNdpsForm({ ...ndpsForm, prescriber: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Witness" value={ndpsForm.witnessName} onChange={(e) => setNdpsForm({ ...ndpsForm, witnessName: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Reference" value={ndpsForm.referenceNumber} onChange={(e) => setNdpsForm({ ...ndpsForm, referenceNumber: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!ndpsForm.drugName.trim() || !ndpsForm.quantity}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/ndps-register', {
                        method: 'POST',
                        body: JSON.stringify({
                          drugName: ndpsForm.drugName.trim(),
                          batchNumber: ndpsForm.batchNumber || undefined,
                          transactionType: ndpsForm.transactionType,
                          quantity: Number(ndpsForm.quantity),
                          patientId: ndpsForm.patientId.trim() || undefined,
                          prescriber: ndpsForm.prescriber || undefined,
                          witnessName: ndpsForm.witnessName || undefined,
                          referenceNumber: ndpsForm.referenceNumber || undefined,
                          notes: ndpsForm.notes || undefined,
                        }),
                      }),
                    'NDPS entry recorded',
                  )
                }
              >
                Record entry
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Drug / Batch</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>In / Out</TableHead>
                <TableHead>Balance</TableHead>
                <TableHead>Patient / Witness</TableHead>
                <TableHead>Occurred</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {ndps.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No NDPS register entries.</TableCell>
                </TableRow>
              ) : null}
              {ndps.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.drugName} {row.batchNumber ? `(${row.batchNumber})` : ''}
                  </TableCell>
                  <TableCell>{row.transactionType}</TableCell>
                  <TableCell>
                    +{row.quantityIn} / -{row.quantityOut}
                  </TableCell>
                  <TableCell>{row.balanceAfter}</TableCell>
                  <TableCell>
                    {[row.patientId ? String(row.patientId).slice(0, 8) : null, row.witnessName].filter(Boolean).join(' / ') || '-'}
                  </TableCell>
                  <TableCell>{row.occurredAt ? new Date(row.occurredAt).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Cold chain' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Input label="Location" value={coldForm.location} onChange={(e) => setColdForm({ ...coldForm, location: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Equipment" value={coldForm.equipmentName} onChange={(e) => setColdForm({ ...coldForm, equipmentName: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Temp °C" type="number" value={coldForm.temperatureC} onChange={(e) => setColdForm({ ...coldForm, temperatureC: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="Min" type="number" value={coldForm.minC} onChange={(e) => setColdForm({ ...coldForm, minC: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="Max" type="number" value={coldForm.maxC} onChange={(e) => setColdForm({ ...coldForm, maxC: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="Humidity %" type="number" value={coldForm.humidityPct} onChange={(e) => setColdForm({ ...coldForm, humidityPct: e.target.value })} />
              </div>
              <div style={{ width: 240 }}>
                <Input label="Corrective action (if alert)" value={coldForm.correctiveAction} onChange={(e) => setColdForm({ ...coldForm, correctiveAction: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!coldForm.location.trim() || coldForm.temperatureC === ''}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/cold-chain', {
                        method: 'POST',
                        body: JSON.stringify({
                          location: coldForm.location.trim(),
                          equipmentName: coldForm.equipmentName || undefined,
                          temperatureC: Number(coldForm.temperatureC),
                          minC: coldForm.minC ? Number(coldForm.minC) : undefined,
                          maxC: coldForm.maxC ? Number(coldForm.maxC) : undefined,
                          humidityPct: coldForm.humidityPct ? Number(coldForm.humidityPct) : undefined,
                          correctiveAction: coldForm.correctiveAction || undefined,
                          notes: coldForm.notes || undefined,
                        }),
                      }),
                    'Cold chain reading logged',
                  )
                }
              >
                Log temperature
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Location</TableHead>
                <TableHead>Equipment</TableHead>
                <TableHead>Temp / Range</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Corrective action</TableHead>
                <TableHead>Recorded</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {cold.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No cold chain readings yet.</TableCell>
                </TableRow>
              ) : null}
              {cold.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.location}</TableCell>
                  <TableCell>{row.equipmentName ?? '-'}</TableCell>
                  <TableCell>
                    {row.temperatureC}°C ({row.minC}–{row.maxC})
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ALERT' ? 'critical' : 'success'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.correctiveAction ?? '-'}</TableCell>
                  <TableCell>{row.recordedAt ? new Date(row.recordedAt).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Auto-reorder' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Input label="Drug name" value={ruleForm.drugName} onChange={(e) => setRuleForm({ ...ruleForm, drugName: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Threshold qty" type="number" value={ruleForm.thresholdQty} onChange={(e) => setRuleForm({ ...ruleForm, thresholdQty: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Reorder qty" type="number" value={ruleForm.reorderQty} onChange={(e) => setRuleForm({ ...ruleForm, reorderQty: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="Lead days" type="number" value={ruleForm.leadDays} onChange={(e) => setRuleForm({ ...ruleForm, leadDays: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!ruleForm.drugName.trim() || !ruleForm.thresholdQty || !ruleForm.reorderQty}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/auto-reorder/rules', {
                        method: 'POST',
                        body: JSON.stringify({
                          drugName: ruleForm.drugName.trim(),
                          thresholdQty: Number(ruleForm.thresholdQty),
                          reorderQty: Number(ruleForm.reorderQty),
                          leadDays: Number(ruleForm.leadDays) || 3,
                          notes: ruleForm.notes || undefined,
                        }),
                      }),
                    'Auto-reorder rule saved',
                  )
                }
              >
                Add rule
              </Button>
              <Button variant="outline" loading={busy} onClick={() => void run(() => apiFetch('/pharmacy/auto-reorder/run', { method: 'POST', body: '{}' }), 'Auto-reorder run complete')}>
                Run auto-reorder
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Drug</TableHead>
                <TableHead>Threshold</TableHead>
                <TableHead>Reorder qty</TableHead>
                <TableHead>Lead days</TableHead>
                <TableHead>Enabled</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {rules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No auto-reorder rules configured.</TableCell>
                </TableRow>
              ) : null}
              {rules.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.drugName}</TableCell>
                  <TableCell>{row.thresholdQty}</TableCell>
                  <TableCell>{row.reorderQty}</TableCell>
                  <TableCell>{row.leadDays}</TableCell>
                  <TableCell>
                    <Badge variant={row.enabled ? 'success' : 'neutral'}>{row.enabled ? 'ON' : 'OFF'}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:write:stock">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/auto-reorder/rules/${row.id}/toggle?enabled=${!row.enabled}`, { method: 'POST', body: '{}' }), 'Rule updated')}>
                        {row.enabled ? 'Disable' : 'Enable'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Reorder proposals</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Drug</TableHead>
                <TableHead>Requested qty</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Note</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {proposals.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.drugName}</TableCell>
                  <TableCell>{row.requestedQuantity}</TableCell>
                  <TableCell>{statusLabel(row.status)}</TableCell>
                  <TableCell>{row.note ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Substitution' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Input label="From drug" value={subForm.fromDrugName} onChange={(e) => setSubForm({ ...subForm, fromDrugName: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="To drug" value={subForm.toDrugName} onChange={(e) => setSubForm({ ...subForm, toDrugName: e.target.value })} />
              </div>
              <div style={{ width: 260 }}>
                <Input label="Reason" value={subForm.reason} onChange={(e) => setSubForm({ ...subForm, reason: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!subForm.fromDrugName.trim() || !subForm.toDrugName.trim()}
                onClick={() => void run(() => apiFetch('/pharmacy/substitution-rules', { method: 'POST', body: JSON.stringify({ fromDrugName: subForm.fromDrugName.trim(), toDrugName: subForm.toDrugName.trim(), reason: subForm.reason || undefined, notes: subForm.notes || undefined }) }), 'Substitution rule created')}
              >
                Add substitution
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>From</TableHead>
                <TableHead>To</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Approved</TableHead>
                <TableHead>Active</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {subs.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No therapeutic substitution rules.</TableCell>
                </TableRow>
              ) : null}
              {subs.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.fromDrugName}</TableCell>
                  <TableCell>{row.toDrugName}</TableCell>
                  <TableCell>{row.reason ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.approved ? 'success' : 'warning'}>{row.approved ? 'APPROVED' : 'PENDING'}</Badge>
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:write:stock">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {!row.approved ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/substitution-rules/${row.id}/approve`, { method: 'POST', body: '{}' }), 'Substitution approved')}>
                            Approve
                          </Button>
                        ) : null}
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/substitution-rules/${row.id}/toggle?active=${!row.active}`, { method: 'POST', body: '{}' }), 'Rule updated')}>
                          {row.active ? 'Disable' : 'Enable'}
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'Rx audit' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 260 }}>
                <PatientField
                  apiFetch={apiFetch}
                  label="Patient (optional)"
                  value={auditForm.patientId}
                  onChange={(id) => setAuditForm({ ...auditForm, patientId: id })}
                />
              </div>
              <div style={{ width: 260 }}>
                <PrescriptionPicker
                  apiFetch={apiFetch}
                  patientId={auditForm.patientId}
                  value={auditForm.prescriptionId}
                  onChange={(id) => setAuditForm({ ...auditForm, prescriptionId: id })}
                />
              </div>
              <div style={{ width: 150 }}>
                <Select label="Audit type" value={auditForm.auditType} onChange={(e) => setAuditForm({ ...auditForm, auditType: e.target.value })}>
                  {['CLINICAL', 'PRESCRIBER', 'DISPENSING', 'DUPLICATE', 'INTERACTION'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 120 }}>
                <Select label="Severity" value={auditForm.severity} onChange={(e) => setAuditForm({ ...auditForm, severity: e.target.value })}>
                  {['LOW', 'MEDIUM', 'HIGH'].map((v) => (
                    <option key={v} value={v}>
                      {v}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 240 }}>
                <Input label="Finding" value={auditForm.finding} onChange={(e) => setAuditForm({ ...auditForm, finding: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Input label="Recommendation" value={auditForm.recommendation} onChange={(e) => setAuditForm({ ...auditForm, recommendation: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!auditForm.finding.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/pharmacy/prescription-audits', {
                        method: 'POST',
                        body: JSON.stringify({
                          prescriptionId: auditForm.prescriptionId.trim() || undefined,
                          patientId: auditForm.patientId.trim() || undefined,
                          auditType: auditForm.auditType,
                          severity: auditForm.severity,
                          finding: auditForm.finding.trim(),
                          recommendation: auditForm.recommendation || undefined,
                        }),
                      }),
                    'Audit finding recorded',
                  )
                }
              >
                Add audit finding
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Type / Severity</TableHead>
                <TableHead>Finding</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Audited</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {audits.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No prescription audit findings.</TableCell>
                </TableRow>
              ) : null}
              {audits.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.auditType} / {row.severity}
                  </TableCell>
                  <TableCell>{row.finding}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'RESOLVED' ? 'success' : row.status === 'ESCALATED' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.auditedAt ? new Date(row.auditedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="pharmacy:write:stock">
                      {row.status === 'OPEN' ? (
                        <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/pharmacy/prescription-audits/${row.id}/resolve`, { method: 'POST', body: JSON.stringify({ resolutionNotes: 'Reviewed and resolved' }) }), 'Audit resolved')}>
                          Resolve
                        </Button>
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

      {tab === 'Analytics' ? (
        <Stack gap={16}>
          {expiryRisk ? (
            <div>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Expiry risk summary</h3>
              <div style={{ display: 'flex', gap: 16, marginBottom: 8 }}>
                <Badge variant="critical">Expired: {expiryRisk.expiredCount}</Badge>
                <Badge variant="warning">Near expiry: {expiryRisk.nearExpiryCount}</Badge>
                <Badge variant="information">Value at risk: {expiryRisk.totalValueAtRisk}</Badge>
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Drug</TableHead>
                    <TableHead>Batch</TableHead>
                    <TableHead>Expiry</TableHead>
                    <TableHead>Qty</TableHead>
                    <TableHead>Value</TableHead>
                    <TableHead>Risk</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(expiryRisk.rows ?? []).map((row: Row) => (
                    <TableRow key={row.stockId ?? `${row.drugName}-${row.batchNumber}`}>
                      <TableCell>{row.drugName}</TableCell>
                      <TableCell>{row.batchNumber ?? '-'}</TableCell>
                      <TableCell>{row.expiryDate}</TableCell>
                      <TableCell>{row.quantityOnHand}</TableCell>
                      <TableCell>{row.valueAtRisk}</TableCell>
                      <TableCell>
                        <Badge variant={row.risk === 'EXPIRED' ? 'critical' : row.risk === 'CRITICAL' ? 'warning' : 'information'}>{row.risk}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          ) : null}
          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Auto-reorder suggestions</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Drug</TableHead>
                  <TableHead>On hand</TableHead>
                  <TableHead>Threshold</TableHead>
                  <TableHead>Suggested qty</TableHead>
                  <TableHead>Estimated cost</TableHead>
                  <TableHead>Urgency</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {suggestions.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No auto-reorder suggestions.</TableCell>
                  </TableRow>
                ) : null}
                {suggestions.map((row) => (
                  <TableRow key={row.stockId}>
                    <TableCell>{row.drugName}</TableCell>
                    <TableCell>{row.quantityOnHand}</TableCell>
                    <TableCell>{row.thresholdQty}</TableCell>
                    <TableCell>{row.suggestedQty}</TableCell>
                    <TableCell>{row.estimatedCost}</TableCell>
                    <TableCell>
                      <Badge variant={row.urgency === 'CRITICAL' ? 'critical' : row.urgency === 'HIGH' ? 'warning' : 'information'}>{row.urgency}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Consumption</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Drug</TableHead>
                  <TableHead>Period</TableHead>
                  <TableHead>Quantity</TableHead>
                  <TableHead>Dispensations</TableHead>
                  <TableHead>Value</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {consumption.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No consumption data.</TableCell>
                  </TableRow>
                ) : null}
                {consumption.map((row, index) => (
                  <TableRow key={`${row.drugName}-${row.period}-${index}`}>
                    <TableCell>{row.drugName}</TableCell>
                    <TableCell>{row.period}</TableCell>
                    <TableCell>{row.quantity}</TableCell>
                    <TableCell>{row.dispensedCount}</TableCell>
                    <TableCell>{row.totalValue}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Vendor performance</h3>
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
          </div>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
