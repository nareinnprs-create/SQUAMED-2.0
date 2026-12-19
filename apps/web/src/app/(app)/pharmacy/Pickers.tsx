'use client';

import { useEffect, useState } from 'react';
import { Input, Select, Stack } from '@squamed/ui';
import { PatientPicker } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Row {
  id?: string | null;
  [key: string]: unknown;
}

function asRows<T extends Row>(value: unknown): T[] {
  return Array.isArray(value) ? (value as T[]) : [];
}

export function PatientField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  label?: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<{ id: string; label: string; mrn?: string | null } | null>(null);
  useEffect(() => {
    if (!value) setSelected(null);
  }, [value]);
  return (
    <PatientPicker
      apiFetch={apiFetch}
      label={label}
      value={selected}
      onSelect={(p) => {
        setSelected(p);
        onChange(p.id);
      }}
      onClear={() => {
        setSelected(null);
        onChange('');
      }}
    />
  );
}

export function AdmissionPicker({
  apiFetch,
  label = 'Admission',
  value,
  onChange,
  patientId,
}: {
  apiFetch: ApiFetch;
  label?: string;
  value: string;
  onChange: (id: string) => void;
  patientId?: string;
}) {
  const [rows, setRows] = useState<Array<{ id: string; patientId?: string | null; patientName?: string | null; status?: string | null }>>([]);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => {
    let cancelled = false;
    const query = patientId ? `?patientId=${encodeURIComponent(patientId)}` : '';
    void apiFetch<unknown>(`/admissions${query}`)
      .then((data) => {
        if (cancelled) return;
        setRows(
          asRows<Row>(data)
            .filter((r) => typeof r.id === 'string')
            .map((r) => ({
              id: String(r.id),
              patientId: typeof r.patientId === 'string' ? r.patientId : null,
              patientName: typeof r.patientName === 'string' ? r.patientName : null,
              status: typeof r.status === 'string' ? r.status : null,
            })),
        );
        setError(null);
      })
      .catch((e) => {
        if (!cancelled) {
          setRows([]);
          setError(e instanceof Error ? e.message : 'Could not load admissions');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, patientId]);
  return (
    <Stack gap={4}>
      <Select label={label} value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">Select admission</option>
        {rows.map((row) => (
          <option key={row.id} value={row.id}>
            {(row.patientName ?? 'Patient')} - {row.id.slice(0, 8)} ({row.status ?? 'admitted'})
          </option>
        ))}
      </Select>
      {error ? <span style={{ fontSize: 12, color: 'var(--sq-critical)' }}>{error}</span> : null}
    </Stack>
  );
}

export interface DrugPickerOption {
  id: string;
  code: string;
  name: string;
  isJanAushadhi?: boolean | null;
  schedule?: string | null;
  isControlled?: boolean | null;
  saltComposition?: string | null;
  manufacturer?: string | null;
  gstRate?: number | null;
  hsnCode?: string | null;
}

export function useDrugOptions(apiFetch: ApiFetch): DrugPickerOption[] {
  const [rows, setRows] = useState<DrugPickerOption[]>([]);
  useEffect(() => {
    let cancelled = false;
    void apiFetch<unknown>('/master-data/drugs?size=200&active=true')
      .then((data) => {
        if (cancelled) return;
        setRows(
          asRows<Row>(data)
            .filter((r) => typeof r.id === 'string' && typeof r.name === 'string')
            .map((r) => ({
              id: String(r.id),
              code: String(r.code ?? ''),
              name: String(r.name),
              isJanAushadhi: typeof r.isJanAushadhi === 'boolean' ? r.isJanAushadhi : null,
              schedule: typeof r.schedule === 'string' ? r.schedule : null,
              isControlled: typeof r.isControlled === 'boolean' ? r.isControlled : null,
              saltComposition: typeof r.saltComposition === 'string' ? r.saltComposition : null,
              manufacturer: typeof r.manufacturer === 'string' ? r.manufacturer : null,
              gstRate: typeof r.gstRate === 'number' ? r.gstRate : null,
              hsnCode: typeof r.hsnCode === 'string' ? r.hsnCode : null,
            })),
        );
      })
      .catch(() => {
        if (!cancelled) setRows([]);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch]);
  return rows;
}

export function SearchableDrugSelect({
  label,
  options,
  value,
  onChange,
  placeholder = 'Search drug name, code, salt or manufacturer',
  allowEmpty = true,
}: {
  label: string;
  options: DrugPickerOption[];
  value: string;
  onChange: (id: string) => void;
  placeholder?: string;
  allowEmpty?: boolean;
}) {
  const [query, setQuery] = useState('');
  const needle = query.trim().toLowerCase();
  const filtered = needle
    ? options.filter((d) =>
        [d.name, d.code, d.saltComposition ?? '', d.manufacturer ?? '', d.isJanAushadhi ? 'jan aushadhi' : '']
          .join(' ')
          .toLowerCase()
          .includes(needle),
      )
    : options;
  return (
    <Stack gap={4}>
      <Input label={`${label} search`} placeholder={placeholder} value={query} onChange={(e) => setQuery(e.target.value)} />
      <Select label={label} value={value} onChange={(e) => onChange(e.target.value)}>
        {allowEmpty ? <option value="">Select drug</option> : null}
        {filtered.map((d) => (
          <option key={d.id} value={d.id}>
            {d.name} ({d.code}){d.isJanAushadhi ? ' - Jan Aushadhi' : ''}
          </option>
        ))}
      </Select>
    </Stack>
  );
}

export interface StockPickerOption {
  id: string;
  drugId?: string | null;
  drugName: string;
  batchNumber?: string | null;
  expiryDate?: string | null;
  quantityOnHand: number;
  unitPrice?: number | null;
  schedule?: string | null;
  barcode?: string | null;
  gstRate?: number | null;
  ward?: string | null;
  binCode?: string | null;
}

export function useStockOptions(apiFetch: ApiFetch): StockPickerOption[] {
  const [rows, setRows] = useState<StockPickerOption[]>([]);
  useEffect(() => {
    let cancelled = false;
    void apiFetch<unknown>('/pharmacy/stock?active=true')
      .then((data) => {
        if (cancelled) return;
        setRows(
          asRows<Row>(data)
            .filter((r) => typeof r.id === 'string' && typeof r.drugName === 'string')
            .map((r) => ({
              id: String(r.id),
              drugId: typeof r.drugId === 'string' ? r.drugId : null,
              drugName: String(r.drugName),
              batchNumber: typeof r.batchNumber === 'string' ? r.batchNumber : null,
              expiryDate: typeof r.expiryDate === 'string' ? r.expiryDate : null,
              quantityOnHand: Number(r.quantityOnHand ?? 0),
              unitPrice: typeof r.unitPrice === 'number' ? r.unitPrice : Number(r.unitPrice ?? 0),
              schedule: typeof r.schedule === 'string' ? r.schedule : null,
              barcode: typeof r.barcode === 'string' ? r.barcode : null,
              gstRate: typeof r.gstRate === 'number' ? r.gstRate : Number(r.gstRate ?? 5),
              ward: typeof r.ward === 'string' ? r.ward : null,
              binCode: typeof r.binCode === 'string' ? r.binCode : null,
            })),
        );
      })
      .catch(() => {
        if (!cancelled) setRows([]);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch]);
  return rows;
}

export function SearchableStockSelect({
  label,
  options,
  value,
  onChange,
  allowEmpty = true,
}: {
  label: string;
  options: StockPickerOption[];
  value: string;
  onChange: (id: string) => void;
  allowEmpty?: boolean;
}) {
  const [query, setQuery] = useState('');
  const needle = query.trim().toLowerCase();
  const filtered = needle
    ? options.filter((s) =>
        [s.drugName, s.batchNumber ?? '', s.barcode ?? '', s.ward ?? '', s.binCode ?? ''].join(' ').toLowerCase().includes(needle),
      )
    : options;
  return (
    <Stack gap={4}>
      <Input label={`${label} search`} placeholder="Search drug, batch or barcode" value={query} onChange={(e) => setQuery(e.target.value)} />
      <Select label={label} value={value} onChange={(e) => onChange(e.target.value)}>
        {allowEmpty ? <option value="">Select stock batch</option> : null}
        {filtered.map((s) => (
          <option key={s.id} value={s.id}>
            {s.drugName} - {s.batchNumber ?? 'no batch'} (qty {s.quantityOnHand}
            {s.ward ? `, ${s.ward}/${s.binCode ?? '-'}` : ''})
          </option>
        ))}
      </Select>
    </Stack>
  );
}

export function PrescriptionPicker({
  apiFetch,
  patientId,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  patientId: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [rows, setRows] = useState<Array<{ id: string; drugName: string; status: string }>>([]);
  useEffect(() => {
    if (!patientId) {
      setRows([]);
      return;
    }
    let cancelled = false;
    void apiFetch<unknown>(`/patient360/${patientId}`)
      .then((view) => {
        if (cancelled) return;
        const encounters =
          view && typeof view === 'object' && Array.isArray((view as { encounters?: unknown }).encounters)
            ? ((view as { encounters: Array<{ prescriptions?: Array<Record<string, unknown>> }> }).encounters ?? [])
            : [];
        const list = encounters
          .flatMap((e) => e.prescriptions ?? [])
          .filter((rx) => typeof rx.id === 'string')
          .map((rx) => ({
            id: String(rx.id),
            drugName: String(rx.drugName ?? 'Prescription'),
            status: String(rx.status ?? ''),
          }));
        setRows(list);
      })
      .catch(() => {
        if (!cancelled) setRows([]);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, patientId]);
  return (
    <Select label="Prescription (optional)" value={value} onChange={(e) => onChange(e.target.value)}>
      <option value="">Select prescription</option>
      {rows.map((rx) => (
        <option key={rx.id} value={rx.id}>
          {rx.drugName} - {rx.status} ({rx.id.slice(0, 8)})
        </option>
      ))}
    </Select>
  );
}
