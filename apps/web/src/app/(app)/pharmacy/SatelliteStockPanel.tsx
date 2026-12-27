'use client';

import { useCallback, useEffect, useState } from 'react';
import {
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
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { formatIndianDate, formatInr } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

export function SatelliteStockPanel({
  apiFetch,
  defaultLocation,
  compact = false,
}: {
  apiFetch: ApiFetch;
  defaultLocation?: string;
  compact?: boolean;
}) {
  const initialLocation = defaultLocation ?? 'MAIN';
  const [location, setLocation] = useState(initialLocation);
  const [locations, setLocations] = useState<Row[]>([]);
  const [stock, setStock] = useState<Row[]>([]);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [transferForm, setTransferForm] = useState({
    fromLocation: initialLocation,
    toLocation: initialLocation === 'EMERGENCY' ? 'MAIN' : 'EMERGENCY',
    drugName: '',
    quantity: '',
    batchNumber: '',
    note: '',
  });
  const [dispenseForm, setDispenseForm] = useState({
    patientId: '',
    encounterId: '',
    patientName: '',
    drugName: '',
    quantity: '',
    prescriptionNumber: '',
    prescriberName: '',
    prescriberRegNo: '',
    notes: '',
  });
  const [lastDispense, setLastDispense] = useState<Row | null>(null);
  const [returnQty, setReturnQty] = useState('');
  const [returnReason, setReturnReason] = useState('');

  useEffect(() => {
    let cancelled = false;
    void apiFetch<Row[]>('/pharmacy/satellite/locations')
      .then((rows) => {
        if (!cancelled) setLocations(asArray(rows));
      })
      .catch(() => {
        if (!cancelled) setLocations([]);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch]);

  const loadStock = useCallback(async () => {
    setLoading(true);
    try {
      const rows = await apiFetch<Row[]>(`/pharmacy/satellite/stock?location=${encodeURIComponent(location)}`);
      setStock(asArray(rows));
      setError(null);
    } catch (e) {
      setStock([]);
      setError(e instanceof Error ? e.message : 'Failed to load satellite stock');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, location]);

  useEffect(() => {
    void loadStock();
  }, [loadStock]);

  function changeLocation(next: string) {
    setLocation(next);
    setTransferForm((prev) => (prev.fromLocation === location ? { ...prev, fromLocation: next } : prev));
  }

  function locationLabel(code: string): string {
    const row = locations.find((l) => String(l.code) === code);
    return row ? `${String(row.name ?? code)} (${code})` : code;
  }

  function locationOptions(selected: string) {
    const codes = locations.map((l) => String(l.code));
    if (selected && !codes.includes(selected)) codes.unshift(selected);
    return codes.map((code) => (
      <option key={code} value={code}>
        {locationLabel(code)}
      </option>
    ));
  }

  async function submitTransfer() {
    const quantity = Number(transferForm.quantity);
    if (!transferForm.drugName.trim() || !(quantity > 0)) {
      setError('Enter a drug name and quantity to transfer.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>('/pharmacy/satellite/transfer', {
        method: 'POST',
        body: JSON.stringify({
          drugName: transferForm.drugName.trim(),
          fromLocation: transferForm.fromLocation,
          toLocation: transferForm.toLocation,
          quantity,
          batchNumber: transferForm.batchNumber.trim() || undefined,
          note: transferForm.note.trim() || undefined,
        }),
      });
      setNotice(
        `Transferred ${String(result.drugName ?? transferForm.drugName.trim())} x${String(result.quantity ?? quantity)} from ${String(result.fromLocation ?? transferForm.fromLocation)} (balance ${String(result.fromBalance ?? '-')}) to ${String(result.toLocation ?? transferForm.toLocation)} (balance ${String(result.toBalance ?? '-')})`,
      );
      setTransferForm((prev) => ({ ...prev, drugName: '', quantity: '', batchNumber: '', note: '' }));
      await loadStock();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to transfer stock');
    } finally {
      setBusy(false);
    }
  }

  async function submitDispense() {
    const quantity = Number(dispenseForm.quantity);
    if (!dispenseForm.patientId.trim() || !dispenseForm.drugName.trim() || !(quantity > 0)) {
      setError('Patient ID, drug name and quantity are required.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>('/pharmacy/satellite/dispense', {
        method: 'POST',
        body: JSON.stringify({
          patientId: dispenseForm.patientId.trim(),
          encounterId: dispenseForm.encounterId.trim() || undefined,
          location,
          drugName: dispenseForm.drugName.trim(),
          quantity,
          prescriptionNumber: dispenseForm.prescriptionNumber.trim() || undefined,
          prescriberName: dispenseForm.prescriberName.trim() || undefined,
          prescriberRegNo: dispenseForm.prescriberRegNo.trim() || undefined,
          patientName: dispenseForm.patientName.trim() || undefined,
          notes: dispenseForm.notes.trim() || undefined,
        }),
      });
      setLastDispense(result);
      setReturnQty(String(result.quantity ?? quantity));
      setReturnReason('');
      const billing = result.billed
        ? `Billed ${formatInr(result.totalPrice)} (charge ${String(result.chargeId ?? '-')}, invoice ${String(result.invoiceId ?? '-')})`
        : 'Not billed';
      setNotice(
        `Dispensed ${String(result.drugName ?? dispenseForm.drugName.trim())} x${String(result.quantity ?? quantity)} at ${String(result.location ?? location)}. ${billing}`,
      );
      setDispenseForm((prev) => ({ ...prev, drugName: '', quantity: '', prescriptionNumber: '', notes: '' }));
      await loadStock();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to dispense');
    } finally {
      setBusy(false);
    }
  }

  async function submitReturn() {
    if (!lastDispense?.dispensationId) return;
    const quantity = Number(returnQty);
    if (!(quantity > 0)) {
      setError('Enter a return quantity.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(
        `/pharmacy/satellite/dispense/${encodeURIComponent(String(lastDispense.dispensationId))}/return`,
        {
          method: 'POST',
          body: JSON.stringify({ quantity, reason: returnReason.trim() || undefined }),
        },
      );
      setNotice(
        `Returned ${String(result.returnedQuantity ?? quantity)} x ${String(lastDispense.drugName ?? '')}. Stock balance ${String(result.stockBalance ?? '-')}${result.creditNoteId ? `, credit note ${String(result.creditNoteId)}` : ''}`,
      );
      setLastDispense(null);
      setReturnQty('');
      setReturnReason('');
      await loadStock();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to return dispensed stock');
    } finally {
      setBusy(false);
    }
  }

  return (
    <ContentPanel padding={compact ? '10px' : '16px'}>
      <Stack gap={compact ? 10 : 14}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', justifyContent: 'space-between' }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>{compact ? 'Satellite stock' : 'Satellite pharmacy stock'}</h2>
          <div style={{ width: 240 }}>
            <Select label="Location" value={location} onChange={(e) => changeLocation(e.target.value)}>
              {locationOptions(location)}
            </Select>
          </div>
        </div>

        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}
        {loading ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading stock...</span> : null}

        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Drug</TableHead>
              <TableHead>Batch</TableHead>
              <TableHead>Expiry</TableHead>
              <TableHead>Qty</TableHead>
              <TableHead>Price</TableHead>
              <TableHead>Bin</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {stock.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No stock at {location}.</TableCell>
              </TableRow>
            ) : null}
            {stock.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>
                  <strong>{String(row.drugName ?? '')}</strong>
                  {row.drugCode ? (
                    <span style={{ marginLeft: 6, fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(row.drugCode)}</span>
                  ) : null}
                </TableCell>
                <TableCell>{row.batchNumber ?? '-'}</TableCell>
                <TableCell>{row.expiryDate ? formatIndianDate(String(row.expiryDate)) : '-'}</TableCell>
                <TableCell>{String(row.quantityOnHand ?? 0)}</TableCell>
                <TableCell>{row.unitPrice != null ? formatInr(row.unitPrice) : '-'}</TableCell>
                <TableCell>{[row.ward, row.binCode].filter(Boolean).join(' / ') || '-'}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>

        <Can anyOf={['pharmacy:transfer:satellite', 'pharmacy:write:stock']}>
          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Transfer stock</div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 170 }}>
                <Select
                  label="From location"
                  value={transferForm.fromLocation}
                  onChange={(e) => setTransferForm({ ...transferForm, fromLocation: e.target.value })}
                >
                  {locationOptions(transferForm.fromLocation)}
                </Select>
              </div>
              <div style={{ width: 170 }}>
                <Select
                  label="To location"
                  value={transferForm.toLocation}
                  onChange={(e) => setTransferForm({ ...transferForm, toLocation: e.target.value })}
                >
                  {locationOptions(transferForm.toLocation)}
                </Select>
              </div>
              <div style={{ width: 200 }}>
                <Input
                  label="Transfer drug name"
                  value={transferForm.drugName}
                  onChange={(e) => setTransferForm({ ...transferForm, drugName: e.target.value })}
                />
              </div>
              <div style={{ width: 100 }}>
                <Input
                  label="Transfer quantity"
                  type="number"
                  value={transferForm.quantity}
                  onChange={(e) => setTransferForm({ ...transferForm, quantity: e.target.value })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input
                  label="Batch number (optional)"
                  value={transferForm.batchNumber}
                  onChange={(e) => setTransferForm({ ...transferForm, batchNumber: e.target.value })}
                />
              </div>
              <div style={{ width: 200 }}>
                <Input
                  label="Transfer note"
                  value={transferForm.note}
                  onChange={(e) => setTransferForm({ ...transferForm, note: e.target.value })}
                />
              </div>
              <Button size="sm" loading={busy} onClick={() => void submitTransfer()}>
                Transfer stock
              </Button>
            </div>
          </Stack>
        </Can>

        <Can anyOf={['pharmacy:dispense:satellite', 'pharmacy:dispense:prescription']}>
          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Dispense from {location}</div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 160 }}>
                <PatientPickerField
                  apiFetch={apiFetch}
                  label="Patient"
                  value={dispenseForm.patientId}
                  onChange={(patientId) => setDispenseForm({ ...dispenseForm, patientId })}
                />
              </div>
              <div style={{ width: 170 }}>
                <Input
                  label="Encounter ID (optional)"
                  value={dispenseForm.encounterId}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, encounterId: e.target.value })}
                />
              </div>
              <div style={{ width: 170 }}>
                <Input
                  label="Patient name"
                  value={dispenseForm.patientName}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, patientName: e.target.value })}
                />
              </div>
              <div style={{ width: 210 }}>
                <Input
                  label="Dispense drug name"
                  value={dispenseForm.drugName}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, drugName: e.target.value })}
                />
              </div>
              <div style={{ width: 100 }}>
                <Input
                  label="Dispense quantity"
                  type="number"
                  value={dispenseForm.quantity}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, quantity: e.target.value })}
                />
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 170 }}>
                <Input
                  label="Prescription number"
                  value={dispenseForm.prescriptionNumber}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, prescriptionNumber: e.target.value })}
                />
              </div>
              <div style={{ width: 170 }}>
                <Input
                  label="Prescriber name"
                  value={dispenseForm.prescriberName}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, prescriberName: e.target.value })}
                />
              </div>
              <div style={{ width: 170 }}>
                <Input
                  label="Prescriber reg no."
                  value={dispenseForm.prescriberRegNo}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, prescriberRegNo: e.target.value })}
                />
              </div>
              <div style={{ width: 220 }}>
                <Input
                  label="Dispense notes"
                  value={dispenseForm.notes}
                  onChange={(e) => setDispenseForm({ ...dispenseForm, notes: e.target.value })}
                />
              </div>
              <Button size="sm" loading={busy} onClick={() => void submitDispense()}>
                Dispense
              </Button>
            </div>
          </Stack>
        </Can>

        {lastDispense ? (
          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Last dispense</div>
            <span style={{ fontSize: 13 }}>
              {String(lastDispense.drugName ?? '')} x{String(lastDispense.quantity ?? '')} -{' '}
              {formatInr(lastDispense.totalPrice)}
              {lastDispense.chargeId ? ` · charge ${String(lastDispense.chargeId)}` : ''}
              {lastDispense.invoiceId ? ` · invoice ${String(lastDispense.invoiceId)}` : ''}
            </span>
            <Can anyOf={['pharmacy:write:stock', 'pharmacy:dispense:satellite', 'pharmacy:dispense:prescription']}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 120 }}>
                  <Input label="Return quantity" type="number" value={returnQty} onChange={(e) => setReturnQty(e.target.value)} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label="Return reason" value={returnReason} onChange={(e) => setReturnReason(e.target.value)} />
                </div>
                <Button size="sm" variant="outline" loading={busy} onClick={() => void submitReturn()}>
                  Return dispense
                </Button>
              </div>
            </Can>
          </Stack>
        ) : null}
      </Stack>
    </ContentPanel>
  );
}
