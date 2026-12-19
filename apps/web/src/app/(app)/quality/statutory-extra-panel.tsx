'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

type RegisterConfig = {
  path: string;
  label: string;
  columns: Array<[string, string]>;
  fields: Array<[string, string, string?]>;
  note?: string;
};

const CONFIG: Record<string, RegisterConfig> = {
  pcpndt: {
    path: '/statutory/pcpndt',
    label: 'PCPNDT register',
    columns: [
      ['formType', 'Form'],
      ['registrationNumber', 'Registration'],
      ['procedureName', 'Procedure'],
      ['gestationalWeeks', 'Gestational weeks'],
      ['declaredBy', 'Declared by'],
    ],
    fields: [
      ['registrationNumber', 'Registration no.'],
      ['procedureName', 'Procedure'],
      ['formType', 'Form (FORM_F/FORM_C)'],
      ['gestationalWeeks', 'Gestational weeks', 'number'],
      ['referringDoctor', 'Referring doctor'],
      ['declaredBy', 'Declared by'],
      ['notes', 'Notes'],
    ],
  },
  radiation: {
    path: '/statutory/radiation',
    label: 'AERB / radiation register',
    columns: [
      ['equipmentName', 'Equipment'],
      ['modality', 'Modality'],
      ['exposureDate', 'Exposure date'],
      ['doseValue', 'Dose'],
      ['doseUnit', 'Unit'],
    ],
    fields: [
      ['equipmentName', 'Equipment'],
      ['modality', 'Modality (XRAY/CT/MRI/... )'],
      ['registrationNumber', 'AERB registration no.'],
      ['operatorName', 'Operator'],
      ['exposureDate', 'Exposure date', 'date'],
      ['doseValue', 'Dose value', 'number'],
      ['doseUnit', 'Dose unit'],
    ],
  },
  'clinical-establishment': {
    path: '/statutory/clinical-establishment',
    label: 'Clinical Establishments Act register',
    columns: [
      ['registerType', 'Type'],
      ['title', 'Entry'],
      ['referenceNo', 'Reference'],
      ['validUntil', 'Valid until'],
      ['status', 'Status'],
    ],
    fields: [
      ['registerType', 'Register type (LICENCE/STAFF/EQUIPMENT/SERVICE)'],
      ['title', 'Entry title'],
      ['referenceNo', 'Reference no.'],
      ['authority', 'Authority'],
      ['entryDate', 'Entry date', 'date'],
      ['validUntil', 'Valid until', 'date'],
      ['status', 'Status'],
    ],
  },
  ndps: {
    path: '/statutory/ndps',
    label: 'NDPS register',
    columns: [
      ['drugName', 'Drug'],
      ['transactionType', 'Type'],
      ['quantityIn', 'In'],
      ['quantityOut', 'Out'],
      ['balance', 'Balance'],
      ['witnessName', 'Witness'],
    ],
    fields: [
      ['drugName', 'Drug name'],
      ['batchNumber', 'Batch no.'],
      ['transactionType', 'Type (RECEIPT/DISPENSING/DESTRUCTION/TRANSFER)'],
      ['quantityIn', 'Quantity in', 'number'],
      ['quantityOut', 'Quantity out', 'number'],
      ['prescriber', 'Prescriber'],
      ['witnessName', 'Witness'],
    ],
  },
  'fire-safety': {
    path: '/statutory/fire-safety',
    label: 'Fire safety register',
    columns: [
      ['checkType', 'Check type'],
      ['performedOn', 'Performed on'],
      ['status', 'Status'],
      ['nextDueOn', 'Next due'],
      ['performedBy', 'Performed by'],
    ],
    fields: [
      ['checkType', 'Check type (INSPECTION/DRILL/EXTINGUISHER/HYDRANT)'],
      ['performedOn', 'Performed on', 'date'],
      ['nextDueOn', 'Next due', 'date'],
      ['performedBy', 'Performed by'],
      ['status', 'Status (COMPLIANT/NON_COMPLIANT)'],
      ['observations', 'Observations'],
    ],
  },
  'organ-donation': {
    path: '/statutory/organ-donation',
    label: 'Organ donation register',
    columns: [
      ['organ', 'Organ'],
      ['status', 'Status'],
      ['donorName', 'Donor'],
      ['recipientRef', 'Recipient ref'],
      ['authorizedBy', 'Authorized by'],
    ],
    fields: [
      ['organ', 'Organ'],
      ['status', 'Status (PLEDGE/CONSENTED/RETRIEVED/TRANSPLANTED/DECLINED)'],
      ['donorName', 'Donor name'],
      ['recipientRef', 'Recipient ref'],
      ['consentRef', 'Consent ref'],
      ['authorizedBy', 'Authorized by'],
      ['notes', 'Notes'],
    ],
  },
};

export function StatutoryExtraPanel({
  apiFetch,
  apiFetchRaw,
  register,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  register: string;
}) {
  const cfg = CONFIG[register];
  const [rows, setRows] = useState<Row[]>([]);
  const [form, setForm] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    if (!cfg) return;
    try {
      const list = await apiFetch<Row[]>(cfg.path);
      setRows(Array.isArray(list) ? list : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to load ${cfg.label}`);
    }
  }, [apiFetch, cfg]);

  useEffect(() => {
    setForm({});
    setNotice(null);
    void load();
  }, [load]);

  if (!cfg) return <StatusIndicator tone="critical" label={`Unknown statutory register: ${register}`} />;

  async function submit() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const body: Record<string, unknown> = {};
      for (const [key, , type] of cfg.fields) {
        const value = (form[key] ?? '').trim();
        if (!value) continue;
        body[key] = type === 'number' ? Number(value) : value;
      }
      await apiFetch(cfg.path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(`${cfg.label} entry filed`);
      setForm({});
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to file ${cfg.label} entry`);
    } finally {
      setBusy(false);
    }
  }

  async function exportCsv() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(`${cfg.path}/export`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `${register}.csv`;
      link.click();
      URL.revokeObjectURL(url);
      setNotice(`${cfg.label} exported`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export CSV');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>{cfg.label}</h2>
          {apiFetchRaw ? (
            <Button variant="outline" loading={busy} onClick={() => void exportCsv()}>
              Export CSV
            </Button>
          ) : null}
        </div>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            {cfg.fields.map(([key, label, type]) => (
              <div key={key} style={{ width: 220 }}>
                <Input
                  label={label}
                  type={type ?? 'text'}
                  value={form[key] ?? ''}
                  onChange={(e) => setForm({ ...form, [key]: e.target.value })}
                />
              </div>
            ))}
            <Button loading={busy} onClick={() => void submit()}>
              File entry
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              {cfg.columns.map(([key, label]) => (
                <TableHead key={key}>{label}</TableHead>
              ))}
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell>No entries yet.</TableCell>
              </TableRow>
            ) : (
              rows.map((row, index) => (
                <TableRow key={String(row.id ?? index)}>
                  {cfg.columns.map(([key]) => (
                    <TableCell key={key}>{row[key] === null || row[key] === undefined ? '-' : String(row[key])}</TableCell>
                  ))}
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
