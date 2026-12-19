'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { formatInr } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function ConsumablesPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [stock, setStock] = useState<Row[]>([]);
  const [issues, setIssues] = useState<Row[]>([]);
  const [implants, setImplants] = useState<Row[]>([]);
  const [schedules, setSchedules] = useState<Row[]>([]);

  const [stockForm, setStockForm] = useState({
    itemCode: '',
    itemName: '',
    category: 'CONSUMABLE',
    batchNumber: '',
    serialNumber: '',
    lotNumber: '',
    catalogNumber: '',
    manufacturer: '',
    expiryDate: '',
    quantityOnHand: '0',
    unitPrice: '0',
    gstRate: '5',
    hsnCode: '',
    barcode: '',
    location: '',
  });
  const [issueForm, setIssueForm] = useState({ surgeryScheduleId: '', theatre: '', notes: '' });
  const [issueLines, setIssueLines] = useState<Array<{ consumableId: string; quantity: string }>>([{ consumableId: '', quantity: '1' }]);

  const load = useCallback(async () => {
    try {
      const [st, iss, imp, sch] = await Promise.all([
        apiFetch<Row[]>('/supplychain/consumables').catch(() => []),
        apiFetch<Row[]>('/supplychain/ot-issues').catch(() => []),
        apiFetch<Row[]>('/supplychain/implants').catch(() => []),
        apiFetch<Row[]>('/surgery/schedules').catch(() => []),
      ]);
      setStock(asArray(st));
      setIssues(asArray(iss));
      setImplants(asArray(imp));
      setSchedules(asArray(sch));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load surgical consumables');
    }
  }, [apiFetch]);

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

  async function createStock() {
    if (!stockForm.itemCode.trim() || !stockForm.itemName.trim()) {
      setError('Item code and item name are required.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/supplychain/consumables', {
        method: 'POST',
        body: JSON.stringify({
          itemCode: stockForm.itemCode.trim(),
          itemName: stockForm.itemName.trim(),
          category: stockForm.category,
          batchNumber: stockForm.batchNumber.trim() || undefined,
          serialNumber: stockForm.serialNumber.trim() || undefined,
          lotNumber: stockForm.lotNumber.trim() || undefined,
          catalogNumber: stockForm.catalogNumber.trim() || undefined,
          manufacturer: stockForm.manufacturer.trim() || undefined,
          expiryDate: stockForm.expiryDate || undefined,
          quantityOnHand: Number(stockForm.quantityOnHand || '0'),
          unitPrice: Number(stockForm.unitPrice || '0'),
          gstRate: Number(stockForm.gstRate || '5'),
          hsnCode: stockForm.hsnCode.trim() || undefined,
          barcode: stockForm.barcode.trim() || undefined,
          location: stockForm.location.trim() || undefined,
          isImplant: stockForm.category === 'IMPLANT',
        }),
      });
      setStockForm({ ...stockForm, itemCode: '', itemName: '', batchNumber: '', serialNumber: '', lotNumber: '', catalogNumber: '', quantityOnHand: '0' });
      setNotice('Consumable / implant stock added');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add consumable stock');
    } finally {
      setBusy(false);
    }
  }

  async function issueToOt() {
    const lines = issueLines.filter((l) => l.consumableId && Number(l.quantity) > 0).map((l) => ({ consumableId: l.consumableId, quantity: Number(l.quantity) }));
    if (!issueForm.surgeryScheduleId || lines.length === 0) {
      setError('Select an OT case and at least one consumable/implant line.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/supplychain/ot-issues', {
        method: 'POST',
        body: JSON.stringify({
          surgeryScheduleId: issueForm.surgeryScheduleId,
          theatre: issueForm.theatre.trim() || undefined,
          notes: issueForm.notes.trim() || undefined,
          lines,
        }),
      });
      setIssueLines([{ consumableId: '', quantity: '1' }]);
      setNotice('Issued to OT and posted to patient billing');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue to OT');
    } finally {
      setBusy(false);
    }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Surgical consumables, implants and OT billing chain</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <Stack gap={14}>
        <Can anyOf="supplychain:write:consumable">
          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Add consumable / implant stock</div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 130 }}>
                <Input label="Item code" value={stockForm.itemCode} onChange={(e) => setStockForm({ ...stockForm, itemCode: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Item name" value={stockForm.itemName} onChange={(e) => setStockForm({ ...stockForm, itemName: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Select label="Category" value={stockForm.category} onChange={(e) => setStockForm({ ...stockForm, category: e.target.value })}>
                  <option value="CONSUMABLE">CONSUMABLE</option>
                  <option value="IMPLANT">IMPLANT</option>
                </Select>
              </div>
              <div style={{ width: 120 }}>
                <Input label="Batch" value={stockForm.batchNumber} onChange={(e) => setStockForm({ ...stockForm, batchNumber: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Serial no." value={stockForm.serialNumber} onChange={(e) => setStockForm({ ...stockForm, serialNumber: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Lot no." value={stockForm.lotNumber} onChange={(e) => setStockForm({ ...stockForm, lotNumber: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Catalog no." value={stockForm.catalogNumber} onChange={(e) => setStockForm({ ...stockForm, catalogNumber: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Manufacturer" value={stockForm.manufacturer} onChange={(e) => setStockForm({ ...stockForm, manufacturer: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Expiry" type="date" value={stockForm.expiryDate} onChange={(e) => setStockForm({ ...stockForm, expiryDate: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="Qty" type="number" value={stockForm.quantityOnHand} onChange={(e) => setStockForm({ ...stockForm, quantityOnHand: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Unit price" type="number" value={stockForm.unitPrice} onChange={(e) => setStockForm({ ...stockForm, unitPrice: e.target.value })} />
              </div>
              <div style={{ width: 80 }}>
                <Input label="GST %" type="number" value={stockForm.gstRate} onChange={(e) => setStockForm({ ...stockForm, gstRate: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="HSN" value={stockForm.hsnCode} onChange={(e) => setStockForm({ ...stockForm, hsnCode: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Barcode" value={stockForm.barcode} onChange={(e) => setStockForm({ ...stockForm, barcode: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Location" value={stockForm.location} onChange={(e) => setStockForm({ ...stockForm, location: e.target.value })} />
              </div>
              <Button size="sm" loading={busy} onClick={() => void createStock()}>
                Add stock
              </Button>
            </div>
          </Stack>
        </Can>

        <Can anyOf="supplychain:write:consumable">
          <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600 }}>Issue consumables / implants to OT case</div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 260 }}>
                <Select label="OT case" value={issueForm.surgeryScheduleId} onChange={(e) => setIssueForm({ ...issueForm, surgeryScheduleId: e.target.value })}>
                  <option value="">Select surgery schedule</option>
                  {schedules.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.procedureName} - {s.patientName ?? String(s.patientId ?? '').slice(0, 8)} ({s.status})
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 140 }}>
                <Input label="Theatre" value={issueForm.theatre} onChange={(e) => setIssueForm({ ...issueForm, theatre: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Notes" value={issueForm.notes} onChange={(e) => setIssueForm({ ...issueForm, notes: e.target.value })} />
              </div>
            </div>
            {issueLines.map((line, index) => (
              <div key={index} style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 320 }}>
                  <Select
                    label={`Consumable / implant line ${index + 1}`}
                    value={line.consumableId}
                    onChange={(e) => {
                      const next = [...issueLines];
                      next[index] = { ...next[index], consumableId: e.target.value };
                      setIssueLines(next);
                    }}
                  >
                    <option value="">Select item</option>
                    {stock.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.itemName} ({s.itemCode}){s.isImplant ? ' - IMPLANT' : ''} - qty {s.quantityOnHand}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 90 }}>
                  <Input
                    label="Qty"
                    type="number"
                    value={line.quantity}
                    onChange={(e) => {
                      const next = [...issueLines];
                      next[index] = { ...next[index], quantity: e.target.value };
                      setIssueLines(next);
                    }}
                  />
                </div>
                {issueLines.length > 1 ? (
                  <Button size="sm" variant="ghost" onClick={() => setIssueLines(issueLines.filter((_, i) => i !== index))}>
                    Remove
                  </Button>
                ) : null}
              </div>
            ))}
            <div style={{ display: 'flex', gap: 8 }}>
              <Button size="sm" variant="outline" onClick={() => setIssueLines([...issueLines, { consumableId: '', quantity: '1' }])}>
                Add line
              </Button>
              <Button size="sm" loading={busy} onClick={() => void issueToOt()}>
                Issue to OT and bill
              </Button>
            </div>
          </Stack>
        </Can>

        <div>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Consumable / implant stock</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Item</TableHead>
                <TableHead>Category</TableHead>
                <TableHead>Batch / Serial / Lot</TableHead>
                <TableHead>Manufacturer / Catalog</TableHead>
                <TableHead>Expiry</TableHead>
                <TableHead>Qty</TableHead>
                <TableHead>Unit price</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stock.length === 0 ? <TableRow><TableCell colSpan={7}>No consumable or implant stock.</TableCell></TableRow> : null}
              {stock.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.itemName} ({s.itemCode})</TableCell>
                  <TableCell><Badge variant={s.isImplant ? 'information' : 'neutral'}>{s.category}</Badge></TableCell>
                  <TableCell>{[s.batchNumber, s.serialNumber, s.lotNumber].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{[s.manufacturer, s.catalogNumber].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{s.expiryDate ?? '-'}</TableCell>
                  <TableCell>{s.quantityOnHand}</TableCell>
                  <TableCell>{formatInr(s.unitPrice)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>

        <div>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>OT issues and billing</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Issue</TableHead>
                <TableHead>OT case</TableHead>
                <TableHead>Patient</TableHead>
                <TableHead>Lines</TableHead>
                <TableHead>Billing</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {issues.length === 0 ? <TableRow><TableCell colSpan={6}>No OT issues yet.</TableCell></TableRow> : null}
              {issues.map((iss) => {
                const lines = asArray(iss.lines);
                const unbilled = lines.some((l) => !l.billed);
                return (
                  <TableRow key={iss.id}>
                    <TableCell>{iss.issueNumber}</TableCell>
                    <TableCell>{String(iss.surgeryScheduleId).slice(0, 8)}</TableCell>
                    <TableCell>{iss.patientId ? String(iss.patientId).slice(0, 8) : '-'}</TableCell>
                    <TableCell>{lines.map((l) => `${l.itemName} x${l.quantity}`).join(', ') || '-'}</TableCell>
                    <TableCell>
                      <Badge variant={unbilled ? 'warning' : 'success'}>{unbilled ? 'PARTIALLY BILLED' : 'BILLED / CHARGED'}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="supplychain:write:consumable">
                        {unbilled ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/supplychain/ot-issues/${iss.id}/bill`, { method: 'POST', body: '{}' }), 'OT issue billed')}>
                            Bill remaining
                          </Button>
                        ) : (
                          '-'
                        )}
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </div>

        <div>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Implant traceability</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Implant</TableHead>
                <TableHead>Serial / Lot / Catalog</TableHead>
                <TableHead>Manufacturer</TableHead>
                <TableHead>OT case / Patient</TableHead>
                <TableHead>Billing</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {implants.length === 0 ? <TableRow><TableCell colSpan={5}>No implants traced yet.</TableCell></TableRow> : null}
              {implants.map((imp) => (
                <TableRow key={imp.id}>
                  <TableCell>{imp.implantName} ({imp.itemCode ?? '-'})</TableCell>
                  <TableCell>{[imp.serialNumber, imp.lotNumber, imp.catalogNumber].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{imp.manufacturer ?? '-'}</TableCell>
                  <TableCell>{String(imp.surgeryScheduleId).slice(0, 8)} / {imp.patientId ? String(imp.patientId).slice(0, 8) : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={imp.billingStatus === 'PENDING' ? 'warning' : 'success'}>{imp.billingStatus}</Badge>
                    {imp.invoiceId ? <span style={{ marginLeft: 6, fontSize: 12 }}>Invoice {String(imp.invoiceId).slice(0, 8)}</span> : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      </Stack>
    </ContentPanel>
  );
}
