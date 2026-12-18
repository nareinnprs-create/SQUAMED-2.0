'use client';

import { useCallback, useEffect, useState } from 'react';
import { DpdpPanel } from './dpdp-panel';
import { Can } from '@/components/can';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';

type Row = Record<string, unknown>;
type Tab = 'mlc' | 'births' | 'deaths' | 'bmw' | 'idsp' | 'schedule-h';

const TABS: Array<{ id: Tab; label: string; path: string; columns: Array<[string, string]> }> = [
  {
    id: 'mlc',
    label: 'MLC',
    path: '/statutory/mlc',
    columns: [
      ['caseNumber', 'Case'],
      ['policeStation', 'Police station'],
      ['injuryType', 'Injury'],
      ['status', 'Status'],
    ],
  },
  {
    id: 'births',
    label: 'Births',
    path: '/statutory/births',
    columns: [
      ['registrationNumber', 'Registration'],
      ['babySex', 'Sex'],
      ['weightGrams', 'Weight (g)'],
      ['deliveryType', 'Delivery'],
    ],
  },
  {
    id: 'deaths',
    label: 'Deaths',
    path: '/statutory/deaths',
    columns: [
      ['registrationNumber', 'Registration'],
      ['immediateCause', 'Immediate cause'],
      ['manner', 'Manner'],
    ],
  },
  {
    id: 'bmw',
    label: 'Bio-medical waste',
    path: '/statutory/bmw',
    columns: [
      ['category', 'Category'],
      ['weightKg', 'Weight (kg)'],
      ['manifestNumber', 'Manifest'],
      ['handedTo', 'Handed to'],
    ],
  },
  {
    id: 'idsp',
    label: 'IDSP',
    path: '/statutory/idsp',
    columns: [
      ['diseaseCode', 'Disease'],
      ['status', 'Status'],
      ['notes', 'Notes'],
    ],
  },
  {
    id: 'schedule-h',
    label: 'Schedule H',
    path: '/statutory/schedule-h',
    columns: [
      ['drugName', 'Drug'],
      ['schedule', 'Schedule'],
      ['quantity', 'Qty'],
      ['dispensedAt', 'Dispensed'],
    ],
  },
];

/** H2.5: the registers an Indian hospital must keep, plus the quality indicators computed from them. */
export function QualityWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState<Tab>('mlc');
  const [rows, setRows] = useState<Row[]>([]);
  const [indicators, setIndicators] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({});

  const active = TABS.find((t) => t.id === tab) ?? TABS[0];

  const load = useCallback(async () => {
    setBusy(true);
    try {
      const [list, inds] = await Promise.all([
        apiFetch<Row[]>(active.path).catch(() => [] as Row[]),
        apiFetch<Row[]>('/statutory/indicators').catch(() => [] as Row[]),
      ]);
      setRows(list ?? []);
      setIndicators(inds ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the register');
    } finally {
      setBusy(false);
    }
  }, [apiFetch, active.path]);

  useEffect(() => {
    void load();
  }, [load]);

  async function file() {
    setBusy(true);
    setError(null);
    try {
      const body: Record<string, unknown> = {};
      for (const [key, value] of Object.entries(form)) {
        if (value.trim() !== '') body[key] = value.trim();
      }
      await apiFetch(active.path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(`Entry filed in ${active.label}`);
      setForm({});
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to file the entry');
    } finally {
      setBusy(false);
    }
  }

  const fields: Record<Tab, Array<[string, string]>> = {
    mlc: [
      ['patientId', 'Patient id'],
      ['policeStation', 'Police station'],
      ['broughtBy', 'Brought by'],
      ['injuryType', 'Injury type'],
    ],
    births: [
      ['motherPatientId', 'Mother patient id'],
      ['babySex', 'Baby sex (male/female)'],
      ['weightGrams', 'Weight (g)'],
      ['deliveryType', 'Delivery type'],
    ],
    deaths: [
      ['patientId', 'Patient id'],
      ['immediateCause', 'Immediate cause'],
      ['manner', 'Manner'],
    ],
    bmw: [
      ['category', 'Category (YELLOW/RED/WHITE/BLUE)'],
      ['weightKg', 'Weight (kg)'],
      ['handedTo', 'Handed to'],
    ],
    idsp: [
      ['patientId', 'Patient id'],
      ['diseaseCode', 'Disease code'],
      ['notes', 'Notes'],
    ],
    'schedule-h': [],
  };

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Quality & statutory registers"
        description="MLC, births, deaths, bio-medical waste, IDSP and the Schedule H dispensing register."
        actions={
          <Button variant="outline" loading={busy} onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <DpdpPanel apiFetch={apiFetch} />

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Indicators</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Indicator</TableHead>
                <TableHead>Value</TableHead>
                <TableHead>Basis</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {indicators.length === 0 ? (
                <TableRow>
                  <TableCell>No indicators yet.</TableCell>
                </TableRow>
              ) : (
                indicators.map((row, index) => (
                  <TableRow key={index}>
                    <TableCell>{String(row.label ?? row.code ?? '')}</TableCell>
                    <TableCell>
                      {String(row.value ?? '')} {String(row.unit ?? '')}
                    </TableCell>
                    <TableCell>{String(row.basis ?? '')}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 12 }}>
            <div style={{ width: 220 }}>
              <Select label="Register" value={tab} onChange={(e) => setTab(e.target.value as Tab)}>
                {TABS.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.label}
                  </option>
                ))}
              </Select>
            </div>
          </div>

          {fields[tab].length > 0 ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                {fields[tab].map(([key, label]) => (
                  <div key={key} style={{ width: 240 }}>
                    <Input
                      label={label}
                      value={form[key] ?? ''}
                      onChange={(e) => setForm({ ...form, [key]: e.target.value })}
                    />
                  </div>
                ))}
                <Button loading={busy} onClick={() => void file()}>
                  File entry
                </Button>
              </div>
            </Can>
          ) : (
            <StatusIndicator tone="information" label="Derived from dispensations of Schedule H / H1 / X drugs." />
          )}

          <Table>
            <TableHeader>
              <TableRow>
                {active.columns.map(([key, label]) => (
                  <TableHead key={key}>{label}</TableHead>
                ))}
              </TableRow>
            </TableHeader>
            <TableBody>
              {rows.length === 0 ? (
                <TableRow>
                  <TableCell>No entries in this register yet.</TableCell>
                </TableRow>
              ) : (
                rows.map((row, index) => (
                  <TableRow key={String(row.id ?? index)}>
                    {active.columns.map(([key]) => (
                      <TableCell key={key}>{row[key] === null || row[key] === undefined ? '—' : String(row[key])}</TableCell>
                    ))}
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
