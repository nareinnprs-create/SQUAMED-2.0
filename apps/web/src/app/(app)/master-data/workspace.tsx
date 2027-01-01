'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
  PageHeader,
  Select,
  Skeleton,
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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { formatInr } from '@/lib/format-inr';
import { SearchableDrugSelect, useDrugOptions } from '../pharmacy/Pickers';

export type CatalogKey =
  | 'drugs'
  | 'lab-tests'
  | 'imaging-procedures'
  | 'procedure-codes'
  | 'diagnosis-codes'
  | 'charge-items'
  | 'vendors'
  | 'equipment'
  | 'employees'
  | 'price-lists';

export type CatalogFieldKind = 'text' | 'number' | 'boolean';

export interface CatalogFieldSpec {
  key: string;
  label: string;
  required?: boolean;
  kind?: CatalogFieldKind;
}

export interface CatalogDetailSpec {
  key: string;
  label: string;
}

export interface CatalogSpec {
  key: CatalogKey;
  label: string;
  details: CatalogDetailSpec[];
  fields: CatalogFieldSpec[];
}

const CODE_FIELD: CatalogFieldSpec = { key: 'code', label: 'Code', required: true };
const NAME_FIELD: CatalogFieldSpec = { key: 'name', label: 'Name', required: true };

export const CATALOGS: CatalogSpec[] = [
  {
    key: 'drugs',
    label: 'Drugs',
    details: [
      { key: 'form', label: 'Form' },
      { key: 'strength', label: 'Strength' },
    ],
    fields: [
      CODE_FIELD,
      NAME_FIELD,
      { key: 'genericName', label: 'Generic name' },
      { key: 'brandName', label: 'Brand name' },
      { key: 'saltComposition', label: 'Salt composition' },
      { key: 'manufacturer', label: 'Manufacturer' },
      { key: 'marketer', label: 'Marketer' },
      { key: 'form', label: 'Form' },
      { key: 'strength', label: 'Strength' },
      { key: 'schedule', label: 'Schedule (OTC/H/H1/X)' },
      { key: 'hsnCode', label: 'HSN code' },
      { key: 'gstRate', label: 'GST rate %', kind: 'number' },
      { key: 'barcode', label: 'Barcode' },
      { key: 'janAushadhiCode', label: 'Jan Aushadhi code' },
      { key: 'isJanAushadhi', label: 'Jan Aushadhi generic', kind: 'boolean' },
      { key: 'isControlled', label: 'Controlled drug', kind: 'boolean' },
      { key: 'requiresPrescription', label: 'Requires prescription', kind: 'boolean' },
    ],
  },
  {
    key: 'lab-tests',
    label: 'Lab tests',
    details: [
      { key: 'category', label: 'Category' },
      { key: 'specimenType', label: 'Specimen' },
    ],
    fields: [CODE_FIELD, NAME_FIELD],
  },
  {
    key: 'imaging-procedures',
    label: 'Imaging',
    details: [
      { key: 'modality', label: 'Modality' },
      { key: 'bodyPart', label: 'Body part' },
    ],
    fields: [CODE_FIELD, NAME_FIELD],
  },
  {
    key: 'procedure-codes',
    label: 'Procedure codes',
    details: [
      { key: 'system', label: 'System' },
      { key: 'category', label: 'Category' },
    ],
    fields: [CODE_FIELD, NAME_FIELD, { key: 'system', label: 'System', required: true }],
  },
  {
    key: 'diagnosis-codes',
    label: 'Diagnosis codes',
    details: [
      { key: 'system', label: 'System' },
      { key: 'chapter', label: 'Chapter' },
    ],
    fields: [CODE_FIELD, NAME_FIELD],
  },
  {
    key: 'charge-items',
    label: 'Charge items',
    details: [
      { key: 'category', label: 'Category' },
      { key: 'priceInr', label: 'Price (₹)' },
    ],
    fields: [CODE_FIELD, NAME_FIELD, { key: 'priceInr', label: 'Price (₹)', kind: 'number' }],
  },
  {
    key: 'vendors',
    label: 'Vendors',
    details: [
      { key: 'contactPerson', label: 'Contact' },
      { key: 'phone', label: 'Phone' },
    ],
    fields: [CODE_FIELD, NAME_FIELD, { key: 'contactPerson', label: 'Contact person' }, { key: 'phone', label: 'Phone' }, { key: 'taxId', label: 'Tax ID' }],
  },
  {
    key: 'equipment',
    label: 'Equipment',
    details: [
      { key: 'category', label: 'Category' },
      { key: 'serialNumber', label: 'Serial no.' },
    ],
    fields: [CODE_FIELD, NAME_FIELD, { key: 'category', label: 'Category' }, { key: 'serialNumber', label: 'Serial number' }, { key: 'location', label: 'Location' }],
  },
  {
    key: 'employees',
    label: 'Employees',
    details: [
      { key: 'designation', label: 'Designation' },
      { key: 'licenseNumber', label: 'License no.' },
    ],
    fields: [
      CODE_FIELD,
      { key: 'firstName', label: 'First name', required: true },
      { key: 'lastName', label: 'Last name', required: true },
      { key: 'designation', label: 'Designation' },
      { key: 'qualification', label: 'Qualification' },
      { key: 'licenseNumber', label: 'License number' },
    ],
  },
  {
    key: 'price-lists',
    label: 'Price lists',
    details: [
      { key: 'currency', label: 'Currency' },
      { key: 'validFrom', label: 'Valid from' },
    ],
    fields: [CODE_FIELD, NAME_FIELD, { key: 'currency', label: 'Currency' }],
  },
];

export const PAGE_SIZE = 20;

export type ActiveFilter = 'all' | 'active' | 'inactive';

/** One wide shape covering the master-data catalog and registry DTOs. */
export interface CatalogDto {
  id: string | null;
  code: string | null;
  name: string | null;
  genericName?: string | null;
  brandName?: string | null;
  saltComposition?: string | null;
  manufacturer?: string | null;
  marketer?: string | null;
  schedule?: string | null;
  hsnCode?: string | null;
  gstRate?: number | null;
  barcode?: string | null;
  janAushadhiCode?: string | null;
  isJanAushadhi?: boolean | null;
  form?: string | null;
  strength?: string | null;
  category?: string | null;
  specimenType?: string | null;
  modality?: string | null;
  bodyPart?: string | null;
  system?: string | null;
  chapter?: string | null;
  priceInr?: number | null;
  contactPerson?: string | null;
  phone?: string | null;
  taxId?: string | null;
  serialNumber?: string | null;
  location?: string | null;
  firstName?: string | null;
  lastName?: string | null;
  designation?: string | null;
  qualification?: string | null;
  licenseNumber?: string | null;
  currency?: string | null;
  validFrom?: string | null;
  isActive: boolean | null;
}

export interface CatalogRow {
  id: string;
  code: string;
  name: string;
  detail: Record<string, string>;
  isActive: boolean;
}

export function buildCatalogQuery(search: string, active: ActiveFilter, page: number): string {
  const params = new URLSearchParams();
  const term = search.trim();
  if (term !== '') params.set('search', term);
  if (active !== 'all') params.set('active', active === 'active' ? 'true' : 'false');
  params.set('page', String(Math.max(0, page)));
  params.set('size', String(PAGE_SIZE));
  const query = params.toString();
  return query === '' ? '' : `?${query}`;
}

export function catalogRowFrom(catalog: CatalogKey, dto: CatalogDto): CatalogRow | null {
  if (!dto.id) return null;
  const spec = CATALOGS.find((entry) => entry.key === catalog);
  const detail: Record<string, string> = {};
  if (spec) {
    for (const entry of spec.details) {
      const value = dto[entry.key as keyof CatalogDto];
      detail[entry.key] = value === null || value === undefined || value === '' ? '' : String(value);
    }
  }
  return {
    id: dto.id,
    code: dto.code ?? '',
    name: dto.name ?? [dto.firstName, dto.lastName].filter((v): v is string => !!v).join(' '),
    detail,
    isActive: dto.isActive ?? true,
  };
}

export function buildCreatePayload(catalog: CatalogKey, values: Record<string, string>): Record<string, unknown> {
  const spec = CATALOGS.find((entry) => entry.key === catalog);
  const payload: Record<string, unknown> = {};
  if (!spec) return payload;
  for (const field of spec.fields) {
    const raw = values[field.key]?.trim() ?? '';
    if (raw === '') continue;
    if (field.kind === 'boolean') {
      payload[field.key] = raw === 'true';
    } else {
      payload[field.key] = field.kind === 'number' ? Number(raw) : raw;
    }
  }
  return payload;
}

export function missingRequired(spec: CatalogSpec, values: Record<string, string>): string[] {
  return spec.fields.filter((field) => field.required && (values[field.key]?.trim() ?? '') === '').map((field) => field.label);
}

export function detailValue(row: CatalogRow, key: string): string {
  const value = row.detail[key] ?? '';
  if (value === '') return '—';
  if (key === 'priceInr' && Number.isFinite(Number(value))) return formatInr(value);
  return value;
}

export type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

export interface CatalogCreateFormProps {
  catalog: CatalogKey;
  apiFetch: ApiFetch;
  onCreated: () => void;
  onError: (message: string) => void;
  hospitalId?: string | null;
}

const HOSPITAL_SCOPED_CATALOGS: CatalogKey[] = ['vendors', 'equipment', 'employees', 'price-lists'];

export function CatalogCreateForm({ catalog, apiFetch, onCreated, onError, hospitalId }: CatalogCreateFormProps) {
  const spec = CATALOGS.find((entry) => entry.key === catalog);
  if (!spec) {
    onError('Unknown catalog.');
    return null;
  }
  return (
    <CatalogCreateFields
      spec={spec}
      apiFetch={apiFetch}
      onCreated={onCreated}
      onError={onError}
      hospitalId={hospitalId}
    />
  );
}

function CatalogCreateFields({
  spec,
  apiFetch,
  onCreated,
  onError,
  hospitalId,
}: {
  spec: CatalogSpec;
  apiFetch: ApiFetch;
  onCreated: () => void;
  onError: (message: string) => void;
  hospitalId?: string | null;
}) {
  const [values, setValues] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);

  async function submit() {
    const missing = missingRequired(spec, values);
    if (missing.length > 0) {
      setValidationError(`Required: ${missing.join(', ')}`);
      return;
    }
    setSubmitting(true);
    setValidationError(null);
    try {
      const payload = buildCreatePayload(spec.key, values);
      if (hospitalId && HOSPITAL_SCOPED_CATALOGS.includes(spec.key)) payload.hospitalId = hospitalId;
      await apiFetch(`/master-data/${spec.key}`, {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      onCreated();
    } catch (e) {
      const message = e instanceof Error ? e.message : 'Failed to create entry';
      setValidationError(message);
      onError(message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={12}>
      {spec.fields.map((field) =>
        field.kind === 'boolean' ? (
          <Select
            key={field.key}
            label={field.label}
            value={values[field.key] ?? ''}
            onChange={(e) => setValues({ ...values, [field.key]: e.target.value })}
          >
            <option value="">Default</option>
            <option value="true">Yes</option>
            <option value="false">No</option>
          </Select>
        ) : (
          <Input
            key={field.key}
            label={field.label}
            required={field.required}
            value={values[field.key] ?? ''}
            onChange={(e) => setValues({ ...values, [field.key]: e.target.value })}
          />
        ),
      )}
      {validationError ? <StatusIndicator tone="critical" label={validationError} /> : null}
      <Button loading={submitting} disabled={missingRequired(spec, values).length > 0} onClick={() => void submit()}>
        Create entry
      </Button>
    </Stack>
  );
}

export interface MasterDataWorkspaceProps {
  apiFetch: ApiFetch;
  hospitalId?: string | null;
}

export function MasterDataWorkspace({ apiFetch, hospitalId }: MasterDataWorkspaceProps) {
  const [catalog, setCatalog] = useState<CatalogKey>('drugs');
  const [search, setSearch] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [active, setActive] = useState<ActiveFilter>('all');
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<CatalogRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [selectedDrugId, setSelectedDrugId] = useState('');
  const [alternatives, setAlternatives] = useState<CatalogDto[]>([]);
  const [altError, setAltError] = useState<string | null>(null);
  const drugOptions = useDrugOptions(apiFetch);

  useEffect(() => {
    if (!selectedDrugId) {
      setAlternatives([]);
      return;
    }
    let cancelled = false;
    void apiFetch<CatalogDto[]>(`/pharmacy/formulary/alternatives?drugId=${encodeURIComponent(selectedDrugId)}`)
      .then((rows) => {
        if (cancelled) return;
        setAlternatives(Array.isArray(rows) ? rows : []);
        setAltError(null);
      })
      .catch((e) => {
        if (!cancelled) {
          setAlternatives([]);
          setAltError(e instanceof Error ? e.message : 'Could not load generic alternatives');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, selectedDrugId]);

  const spec = CATALOGS.find((entry) => entry.key === catalog) ?? CATALOGS[0];

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const query = buildCatalogQuery(appliedSearch, active, page);
      const data = await apiFetch<CatalogDto[]>(`/master-data/${catalog}${query}`);
      setRows((data ?? []).map((dto) => catalogRowFrom(catalog, dto)).filter((row): row is CatalogRow => row !== null));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load catalog');
      setRows([]);
    } finally {
      setLoading(false);
    }
  }, [apiFetch, catalog, appliedSearch, active, page]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['config', 'patient'], load);

  async function toggleActive(row: CatalogRow) {
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/master-data/${catalog}/${row.id}/active`, {
        method: 'PATCH',
        body: JSON.stringify({ isActive: !row.isActive }),
      });
      setNotice(`${row.name} ${row.isActive ? 'deactivated' : 'activated'}.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update entry');
    }
  }

  function switchCatalog(key: string) {
    setCatalog(key as CatalogKey);
    setPage(0);
    setSearch('');
    setAppliedSearch('');
    setNotice(null);
  }

  const hasMore = rows.length === PAGE_SIZE;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Master data')}
        description={t('Clinical catalogs used across orders, prescriptions and billing.')}
        actions={
          <Can anyOf="master-data:write:catalog">
            <Button size="sm" onClick={() => { setError(null); setCreateOpen(true); }}>New entry</Button>
          </Can>
        }
      />

      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}

      <div style={{ height: 16 }} />

      <Tabs value={catalog} onValueChange={switchCatalog}>
        <TabsList>
          {CATALOGS.map((entry) => (
            <TabsTrigger key={entry.key} value={entry.key}>
              {entry.label}
            </TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value={catalog}>
          <Stack gap={16}>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 240 }}>
                <Input
                  label={`Search ${spec.label.toLowerCase()}`}
                  aria-label={`Search ${spec.label.toLowerCase()}`}
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      setPage(0);
                      setAppliedSearch(search);
                    }
                  }}
                />
              </div>
              <Button variant="outline" onClick={() => { setPage(0); setAppliedSearch(search); }}>
                {t('Search')}
              </Button>
              <div style={{ width: 160 }}>
                <Select label={t('Status')} value={active} onChange={(e) => { setPage(0); setActive(e.target.value as ActiveFilter); }}>
                  <option value="all">{t('All')}</option>
                  <option value="active">{t('Active')}</option>
                  <option value="inactive">{t('Inactive')}</option>
                </Select>
              </div>
              <Button variant="outline" onClick={() => void load()}>
                {t('Refresh')}
              </Button>
            </Stack>

            <ContentPanel>
              {loading && rows.length === 0 ? (
                <div role="status" aria-busy="true" aria-label={`Loading ${spec.label.toLowerCase()}`} style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: 4 }}>
                  {[0, 1, 2, 3, 4].map((row) => (
                    <div key={row} style={{ display: 'flex', gap: 16 }}>
                      {[0, 1, 2, 3].map((cell) => (
                        <Skeleton key={cell} width="25%" height={14} radius={4} />
                      ))}
                    </div>
                  ))}
                </div>
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Code')}</TableHead>
                      <TableHead>{t('Name')}</TableHead>
                      {spec.details.map((entry) => (
                        <TableHead key={entry.key}>{entry.label}</TableHead>
                      ))}
                      <TableHead>{t('Status')}</TableHead>
                      <TableHead>{t('Actions')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rows.length === 0 ? (
                      <TableRow>
                        <TableCell>No {spec.label.toLowerCase()} found.</TableCell>
                      </TableRow>
                    ) : (
                      rows.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            <strong>{row.code}</strong>
                          </TableCell>
                          <TableCell>{row.name}</TableCell>
                          {spec.details.map((entry) => (
                            <TableCell key={entry.key}>{detailValue(row, entry.key)}</TableCell>
                          ))}
                          <TableCell>
                            <Badge variant={row.isActive ? 'success' : 'neutral'}>{row.isActive ? 'Active' : 'Inactive'}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="master-data:write:catalog">
                              <Button size="sm" variant="outline" onClick={() => void toggleActive(row)}>
                                {row.isActive ? 'Deactivate' : 'Activate'}
                              </Button>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              )}
            </ContentPanel>

            {catalog === 'drugs' ? (
              <ContentPanel>
                <Stack gap={10}>
                  <div style={{ fontWeight: 600 }}>Brand / salt / manufacturer mapping and Jan Aushadhi generic alternatives</div>
                  <div style={{ maxWidth: 380 }}>
                    <SearchableDrugSelect
                      label="Select drug to find salt-matched alternatives"
                      options={drugOptions}
                      value={selectedDrugId}
                      onChange={setSelectedDrugId}
                    />
                  </div>
                  {altError ? <StatusIndicator tone="critical" label={altError} /> : null}
                  {selectedDrugId ? (
                    alternatives.length === 0 && !altError ? (
                      <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No salt-matched alternatives found in drug master.</span>
                    ) : (
                      <Table>
                        <TableHeader>
                          <TableRow>
                            <TableHead>Drug</TableHead>
                            <TableHead>Salt composition</TableHead>
                            <TableHead>Manufacturer</TableHead>
                            <TableHead>Type</TableHead>
                            <TableHead>Schedule</TableHead>
                          </TableRow>
                        </TableHeader>
                        <TableBody>
                          {alternatives.map((alt) => (
                            <TableRow key={alt.id ?? alt.code ?? alt.name ?? 'alternative'}>
                              <TableCell>
                                <strong>{alt.name}</strong> ({alt.code})
                              </TableCell>
                              <TableCell>{alt.saltComposition ?? '-'}</TableCell>
                              <TableCell>{alt.manufacturer ?? '-'}</TableCell>
                              <TableCell>
                                <Badge variant={alt.isJanAushadhi ? 'success' : 'neutral'}>
                                  {alt.isJanAushadhi ? 'JAN AUSHADHI' : 'BRANDED / GENERIC'}
                                </Badge>
                              </TableCell>
                              <TableCell>{alt.schedule ?? '-'}</TableCell>
                            </TableRow>
                          ))}
                        </TableBody>
                      </Table>
                    )
                  ) : null}
                </Stack>
              </ContentPanel>
            ) : null}

            <Stack direction="row" gap={8}>
              <Button size="sm" variant="outline" disabled={page === 0 || loading} onClick={() => setPage(page - 1)}>
                Previous page
              </Button>
              <Button size="sm" variant="outline" disabled={!hasMore || loading} onClick={() => setPage(page + 1)}>
                Next page
              </Button>
            </Stack>
          </Stack>
        </TabsContent>
      </Tabs>

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title={`New ${spec.label.toLowerCase().replace(/s$/, '')} entry`}
        description={`Add an entry to the ${spec.label.toLowerCase()} catalog.`}
        size="md"
        footer={null}
      >
        <CatalogCreateForm
          catalog={catalog}
          apiFetch={apiFetch}
          hospitalId={hospitalId}
          onCreated={() => {
            setCreateOpen(false);
            setNotice('Entry created.');
            void load();
          }}
          onError={setError}
        />
      </Modal>
    </div>
  );
}

