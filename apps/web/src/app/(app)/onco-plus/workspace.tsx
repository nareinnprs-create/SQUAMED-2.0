'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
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

type Row = Record<string, unknown> & { id: string; status: string };

interface FieldDef {
  name: string;
  label: string;
  type?: 'text' | 'date' | 'number' | 'textarea' | 'select';
  options?: string[];
  optional?: boolean;
}

interface ActionDef {
  label: string;
  to: string;
  from?: string[];
}

interface TabDef {
  key: string;
  label: string;
  path: string;
  writePermission: string;
  columns: { key: string; label: string }[];
  fields: FieldDef[];
  submitLabel: string;
  actions: ActionDef[];
  notice: string;
}

const ONCO_WRITE = 'oncoplus:write:case';
const TRANSPLANT_WRITE = 'oncoplus:manage:transplant';

const TABS: TabDef[] = [
  {
    key: 'radiotherapy',
    label: 'Radiotherapy',
    path: '/onco-plus/radiotherapy',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'site', label: 'Site' },
      { key: 'doseGy', label: 'Dose (Gy)' },
      { key: 'fractions', label: 'Fractions' },
      { key: 'status', label: 'Status' },
      { key: 'approvedAt', label: 'Approved at' },
    ],
    fields: [
      { name: 'patientId', label: 'Radiotherapy patient ID' },
      { name: 'site', label: 'Radiotherapy site' },
      { name: 'doseGy', label: 'Dose (Gy)', type: 'number' },
      { name: 'fractions', label: 'Fractions', type: 'number' },
    ],
    submitLabel: 'Create radiotherapy plan',
    actions: [
      { label: 'Approve', to: 'APPROVED', from: ['PLANNED'] },
      { label: 'Start', to: 'IN_PROGRESS', from: ['APPROVED'] },
      { label: 'Complete', to: 'COMPLETED', from: ['IN_PROGRESS'] },
    ],
    notice: 'Radiotherapy plan saved.',
  },
  {
    key: 'nuclear-medicine',
    label: 'Nuclear medicine',
    path: '/onco-plus/nuclear-medicine',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'isotope', label: 'Isotope' },
      { key: 'scanType', label: 'Scan type' },
      { key: 'status', label: 'Status' },
      { key: 'reportedAt', label: 'Reported at' },
    ],
    fields: [
      { name: 'patientId', label: 'Nuclear medicine patient ID' },
      { name: 'isotope', label: 'Isotope' },
      { name: 'scanType', label: 'Scan type' },
    ],
    submitLabel: 'Create scan order',
    actions: [
      { label: 'Mark performed', to: 'PERFORMED', from: ['ORDERED'] },
      { label: 'Mark reported', to: 'REPORTED', from: ['PERFORMED'] },
    ],
    notice: 'Nuclear medicine scan saved.',
  },
  {
    key: 'tumour-board',
    label: 'Tumour board',
    path: '/onco-plus/tumour-board',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'diagnosis', label: 'Diagnosis' },
      { key: 'recommendation', label: 'Recommendation' },
      { key: 'status', label: 'Status' },
      { key: 'heldAt', label: 'Held at' },
    ],
    fields: [
      { name: 'patientId', label: 'Tumour board patient ID' },
      { name: 'diagnosis', label: 'Diagnosis' },
      { name: 'recommendation', label: 'Recommendation', type: 'textarea', optional: true },
    ],
    submitLabel: 'Create tumour board case',
    actions: [
      { label: 'Mark held', to: 'HELD', from: ['SCHEDULED'] },
      { label: 'Adjourn', to: 'ADJOURNED', from: ['SCHEDULED', 'HELD'] },
    ],
    notice: 'Tumour board case saved.',
  },
  {
    key: 'cancer-registry',
    label: 'Cancer registry',
    path: '/onco-plus/cancer-registry',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'registryType', label: 'Registry' },
      { key: 'period', label: 'Period' },
      { key: 'status', label: 'Status' },
      { key: 'submittedAt', label: 'Submitted at' },
    ],
    fields: [
      { name: 'patientId', label: 'Registry patient ID', optional: true },
      { name: 'registryType', label: 'Registry type', type: 'select', options: ['HBCR', 'NCRP'] },
      { name: 'period', label: 'Registry period' },
    ],
    submitLabel: 'Create registry submission',
    actions: [
      { label: 'Submit', to: 'SUBMITTED', from: ['PENDING'] },
      { label: 'Mark accepted', to: 'ACCEPTED', from: ['SUBMITTED'] },
    ],
    notice: 'Cancer registry submission saved.',
  },
  {
    key: 'survivorship',
    label: 'Survivorship',
    path: '/onco-plus/survivorship',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'visitDate', label: 'Visit date' },
      { key: 'status', label: 'Status' },
      { key: 'notes', label: 'Notes' },
    ],
    fields: [
      { name: 'patientId', label: 'Survivorship patient ID' },
      { name: 'visitDate', label: 'Survivorship visit date', type: 'date' },
      { name: 'notes', label: 'Survivorship notes', type: 'textarea', optional: true },
    ],
    submitLabel: 'Create survivorship follow-up',
    actions: [
      { label: 'Mark completed', to: 'COMPLETED', from: ['PLANNED'] },
      { label: 'Mark lost', to: 'LOST', from: ['PLANNED'] },
    ],
    notice: 'Survivorship follow-up saved.',
  },
  {
    key: 'clinical-trials',
    label: 'Clinical trials',
    path: '/onco-plus/clinical-trials',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'trialCode', label: 'Trial code' },
      { key: 'phase', label: 'Phase' },
      { key: 'status', label: 'Status' },
      { key: 'enrolledAt', label: 'Enrolled at' },
    ],
    fields: [
      { name: 'patientId', label: 'Trial patient ID' },
      { name: 'trialCode', label: 'Trial code' },
      { name: 'phase', label: 'Trial phase', optional: true },
    ],
    submitLabel: 'Add trial patient',
    actions: [
      { label: 'Enroll', to: 'ENROLLED', from: ['SCREENING'] },
      { label: 'Start treatment', to: 'ON_TREATMENT', from: ['ENROLLED'] },
      { label: 'Complete trial', to: 'COMPLETED', from: ['ON_TREATMENT'] },
      { label: 'Withdraw', to: 'WITHDRAWN', from: ['SCREENING', 'ENROLLED', 'ON_TREATMENT'] },
    ],
    notice: 'Clinical trial patient saved.',
  },
  {
    key: 'nutrition',
    label: 'Nutrition',
    path: '/onco-plus/nutrition',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'planSummary', label: 'Plan summary' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { name: 'patientId', label: 'Nutrition patient ID' },
      { name: 'planSummary', label: 'Nutrition plan summary', type: 'textarea', optional: true },
    ],
    submitLabel: 'Create nutrition plan',
    actions: [{ label: 'Complete plan', to: 'COMPLETED', from: ['ACTIVE'] }],
    notice: 'Nutrition plan saved.',
  },
  {
    key: 'chemo-cycles',
    label: 'Chemo cycles',
    path: '/onco-plus/chemo-cycles',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'regimen', label: 'Regimen' },
      { key: 'cycleNo', label: 'Cycle' },
      { key: 'status', label: 'Status' },
      { key: 'startedAt', label: 'Started at' },
      { key: 'completedAt', label: 'Completed at' },
    ],
    fields: [
      { name: 'patientId', label: 'Chemo patient ID' },
      { name: 'regimen', label: 'Chemo regimen' },
      { name: 'cycleNo', label: 'Cycle number', type: 'number' },
    ],
    submitLabel: 'Create chemo cycle',
    actions: [
      { label: 'Start cycle', to: 'STARTED', from: ['PLANNED'] },
      { label: 'Delay cycle', to: 'DELAYED', from: ['PLANNED'] },
      { label: 'Complete cycle', to: 'COMPLETED', from: ['STARTED'] },
    ],
    notice: 'Chemo cycle saved.',
  },
  {
    key: 'transplant-workup',
    label: 'Transplant workup',
    path: '/onco-plus/transplant-workup',
    writePermission: TRANSPLANT_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'organ', label: 'Organ' },
      { key: 'donorName', label: 'Donor' },
      { key: 'status', label: 'Status' },
      { key: 'clearedAt', label: 'Cleared at' },
    ],
    fields: [
      { name: 'patientId', label: 'Workup patient ID' },
      { name: 'organ', label: 'Transplant organ' },
      { name: 'donorName', label: 'Donor name', optional: true },
    ],
    submitLabel: 'Create transplant workup',
    actions: [
      { label: 'Clear workup', to: 'CLEARED', from: ['PENDING', 'ON_HOLD'] },
      { label: 'Put on hold', to: 'ON_HOLD', from: ['PENDING'] },
    ],
    notice: 'Transplant workup saved.',
  },
  {
    key: 'notto',
    label: 'NOTTO',
    path: '/onco-plus/notto',
    writePermission: TRANSPLANT_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'donorRef', label: 'Donor reference' },
      { key: 'status', label: 'Status' },
      { key: 'approvedAt', label: 'Approved at' },
    ],
    fields: [
      { name: 'patientId', label: 'NOTTO patient ID', optional: true },
      { name: 'donorRef', label: 'NOTTO donor reference', optional: true },
    ],
    submitLabel: 'Create NOTTO request',
    actions: [
      { label: 'Approve NOTTO', to: 'APPROVED', from: ['PENDING'] },
      { label: 'Reject NOTTO', to: 'REJECTED', from: ['PENDING'] },
    ],
    notice: 'NOTTO request saved.',
  },
  {
    key: 'brain-death',
    label: 'Brain death',
    path: '/onco-plus/brain-death',
    writePermission: TRANSPLANT_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'panelMembers', label: 'Panel members' },
      { key: 'status', label: 'Status' },
      { key: 'certifiedAt', label: 'Certified at' },
    ],
    fields: [
      { name: 'patientId', label: 'Brain death patient ID' },
      { name: 'panelMembers', label: 'Brain death panel members', optional: true },
    ],
    submitLabel: 'Create brain death certification',
    actions: [{ label: 'Certify brain death', to: 'CERTIFIED', from: ['PENDING'] }],
    notice: 'Brain death certification saved.',
  },
  {
    key: 'immunosuppression',
    label: 'Immunosuppression',
    path: '/onco-plus/immunosuppression',
    writePermission: TRANSPLANT_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'drugLevel', label: 'Drug level' },
      { key: 'visitDate', label: 'Visit date' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { name: 'patientId', label: 'Immunosuppression patient ID' },
      { name: 'drugLevel', label: 'Drug level', optional: true },
      { name: 'visitDate', label: 'Immunosuppression visit date', type: 'date' },
    ],
    submitLabel: 'Create immunosuppression follow-up',
    actions: [
      { label: 'Mark completed', to: 'COMPLETED', from: ['SCHEDULED'] },
      { label: 'Mark overdue', to: 'OVERDUE', from: ['SCHEDULED'] },
    ],
    notice: 'Immunosuppression follow-up saved.',
  },
  {
    key: 'stemi',
    label: 'STEMI',
    path: '/onco-plus/stemi',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'doorToBalloonMin', label: 'Door to balloon (min)' },
      { key: 'status', label: 'Status' },
      { key: 'activatedAt', label: 'Activated at' },
    ],
    fields: [
      { name: 'patientId', label: 'STEMI patient ID' },
      { name: 'doorToBalloonMin', label: 'Door to balloon minutes', type: 'number', optional: true },
    ],
    submitLabel: 'Create STEMI case',
    actions: [
      { label: 'Activate STEMI', to: 'ACTIVATED', from: ['ARRIVED'] },
      { label: 'Move to cath lab', to: 'CATH_LAB', from: ['ACTIVATED'] },
      { label: 'Complete STEMI', to: 'COMPLETED', from: ['CATH_LAB'] },
    ],
    notice: 'STEMI case saved.',
  },
  {
    key: 'cath-recovery',
    label: 'Cath recovery',
    path: '/onco-plus/cath-recovery',
    writePermission: ONCO_WRITE,
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'sheathRemoved', label: 'Sheath removed' },
      { key: 'status', label: 'Status' },
      { key: 'dischargedAt', label: 'Discharged at' },
    ],
    fields: [{ name: 'patientId', label: 'Cath recovery patient ID' }],
    submitLabel: 'Create recovery record',
    actions: [
      { label: 'Discharge', to: 'DISCHARGED', from: ['OBSERVATION'] },
      { label: 'Transfer', to: 'TRANSFERRED', from: ['OBSERVATION'] },
    ],
    notice: 'Cath recovery record saved.',
  },
];

const SUMMARY_CARDS: { key: string; label: string }[] = [
  { key: 'activeRadiotherapy', label: 'Active radiotherapy' },
  { key: 'pendingNuclearScans', label: 'Pending nuclear scans' },
  { key: 'tumourBoardScheduled', label: 'Tumour board scheduled' },
  { key: 'pendingRegistrySubmissions', label: 'Pending registry submissions' },
  { key: 'survivorshipPlanned', label: 'Survivorship planned' },
  { key: 'activeTrials', label: 'Active trials' },
  { key: 'activeChemoCycles', label: 'Active chemo cycles' },
  { key: 'pendingWorkups', label: 'Pending workups' },
  { key: 'pendingNotto', label: 'Pending NOTTO' },
  { key: 'pendingBrainDeath', label: 'Pending brain death' },
  { key: 'overdueImmunosuppression', label: 'Overdue immunosuppression' },
  { key: 'activeStemiCases', label: 'Active STEMI cases' },
  { key: 'cathRecoveryObservation', label: 'Cath recovery observation' },
];

function emptyForm(tab: TabDef): Record<string, string> {
  const form: Record<string, string> = {};
  for (const field of tab.fields) {
    form[field.name] = field.type === 'select' && field.options?.length ? field.options[0] : '';
  }
  return form;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'COMPLETED', 'REPORTED', 'HELD', 'ACCEPTED', 'ENROLLED', 'ON_TREATMENT', 'CLEARED', 'CERTIFIED', 'DISCHARGED', 'ACTIVE', 'STARTED'].includes(upper)) {
    return 'success';
  }
  if (['ADJOURNED', 'LOST', 'WITHDRAWN', 'DELAYED', 'ON_HOLD', 'REJECTED', 'OVERDUE', 'TRANSFERRED'].includes(upper)) return 'critical';
  if (['PLANNED', 'PENDING', 'ORDERED', 'SCHEDULED', 'SCREENING', 'OBSERVATION', 'ARRIVED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'SUBMITTED', 'PERFORMED', 'ACTIVATED', 'CATH_LAB'].includes(upper)) return 'information';
  return 'neutral';
}

function displayCell(row: Row, key: string): string {
  const value = row[key];
  if (value === null || value === undefined || value === '') return '-';
  if (key === 'patientId' && typeof value === 'string') return value.slice(0, 8);
  if (typeof value === 'boolean') return value ? 'Yes' : 'No';
  return String(value);
}

export function OncoPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('radiotherapy');
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Record<string, number> | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(() =>
    Object.fromEntries(TABS.map((def) => [def.key, emptyForm(def)])),
  );
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const results = await Promise.all([
        ...TABS.map((def) => apiFetch<Row[]>(def.path).catch(() => [] as Row[])),
        apiFetch<Record<string, number>>('/onco-plus/summary').catch(() => null),
      ]);
      const next: Record<string, Row[]> = {};
      TABS.forEach((def, index) => {
        const list = results[index] as Row[];
        next[def.key] = Array.isArray(list) ? list : [];
      });
      setRows(next);
      const summaryResult = results[TABS.length] as Record<string, number> | null;
      setSummary(summaryResult && typeof summaryResult === 'object' ? summaryResult : null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load oncology plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['oncoplus'], load);

  async function act(path: string, key: string, body: Record<string, unknown>, method = 'POST') {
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

  async function createRow(def: TabDef) {
    const form = forms[def.key] ?? emptyForm(def);
    const body: Record<string, unknown> = {};
    for (const field of def.fields) {
      const raw = (form[field.name] ?? '').trim();
      if (raw === '') {
        body[field.name] = null;
      } else if (field.type === 'number') {
        body[field.name] = Number(raw);
      } else {
        body[field.name] = raw;
      }
    }
    const ok = await act(def.path, `${def.key}-create`, body, 'POST');
    if (ok) {
      setForms((prev) => ({ ...prev, [def.key]: emptyForm(def) }));
      setNotice(def.notice);
    }
  }

  function canSubmit(def: TabDef): boolean {
    const form = forms[def.key] ?? {};
    return def.fields.filter((f) => !f.optional).every((f) => (form[f.name] ?? '').trim() !== '');
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Oncology, Transplant & Cath Lab Plus')}
        description="Radiotherapy, nuclear medicine, tumour board, cancer registry, survivorship, trials, nutrition, chemo, transplant, NOTTO, brain death, immunosuppression, STEMI and cath recovery."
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
            {SUMMARY_CARDS.map((card) => (
              <ContentPanel key={card.key}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{String(summary[card.key] ?? 0)}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            {TABS.map((def) => (
              <TabsTrigger key={def.key} value={def.key}>
                {def.label}
              </TabsTrigger>
            ))}
          </TabsList>

          {TABS.map((def) => {
            const list = rows[def.key] ?? [];
            const form = forms[def.key] ?? emptyForm(def);
            return (
              <TabsContent key={def.key} value={def.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {def.columns.map((col) => (
                            <TableHead key={col.key}>{col.label}</TableHead>
                          ))}
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {list.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={def.columns.length + 1}>No records yet.</TableCell>
                          </TableRow>
                        ) : null}
                        {list.map((row) => (
                          <TableRow key={row.id}>
                            {def.columns.map((col) => (
                              <TableCell key={col.key}>
                                {col.key === 'status' ? (
                                  <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                                ) : (
                                  displayCell(row, col.key)
                                )}
                              </TableCell>
                            ))}
                            <TableCell>
                              <Can anyOf={def.writePermission}>
                                <div style={{ display: 'flex', gap: 6 }}>
                                  {def.actions
                                    .filter((action) => !action.from || action.from.includes(row.status))
                                    .map((action) => (
                                      <Button
                                        key={action.to}
                                        size="sm"
                                        variant="outline"
                                        disabled={busy === `${def.key}-${row.id}`}
                                        onClick={() =>
                                          void act(`${def.path}/${row.id}/status`, `${def.key}-${row.id}`, { status: action.to }, 'PATCH')
                                        }
                                      >
                                        {action.label}
                                      </Button>
                                    ))}
                                </div>
                              </Can>
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </ContentPanel>

                  <Can anyOf={def.writePermission}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{def.submitLabel}</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {def.fields
                            .filter((field) => field.type !== 'textarea')
                            .map((field) => {
                              const value = form[field.name] ?? '';
                              const update = (nextValue: string) =>
                                setForms((prev) => ({ ...prev, [def.key]: { ...prev[def.key], [field.name]: nextValue } }));
                              if (field.type === 'select') {
                                return (
                                  <Select key={field.name} label={field.label} value={value} onChange={(e) => update(e.target.value)}>
                                    {(field.options ?? []).map((option) => (
                                      <option key={option} value={option}>
                                        {option}
                                      </option>
                                    ))}
                                  </Select>
                                );
                              }
                              return (
                                <Input
                                  key={field.name}
                                  label={field.label}
                                  type={field.type === 'date' ? 'date' : field.type === 'number' ? 'number' : 'text'}
                                  value={value}
                                  onChange={(e) => update(e.target.value)}
                                />
                              );
                            })}
                        </div>
                        {def.fields
                          .filter((field) => field.type === 'textarea')
                          .map((field) => (
                            <Textarea
                              key={field.name}
                              aria-label={field.label}
                              rows={2}
                              value={form[field.name] ?? ''}
                              onChange={(e) =>
                                setForms((prev) => ({ ...prev, [def.key]: { ...prev[def.key], [field.name]: e.target.value } }))
                              }
                            />
                          ))}
                        <div>
                          <Button disabled={busy === `${def.key}-create` || !canSubmit(def)} onClick={() => void createRow(def)}>
                            {def.submitLabel}
                          </Button>
                        </div>
                      </div>
                    </ContentPanel>
                  </Can>
                </Stack>
              </TabsContent>
            );
          })}
        </Tabs>
      </Stack>
    </div>
  );
}
