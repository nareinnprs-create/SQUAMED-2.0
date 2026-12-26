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

type Row = Record<string, unknown>;
type FieldKind = 'text' | 'number' | 'date' | 'datetime' | 'select' | 'checkbox' | 'textarea';

interface FieldDef {
  name: string;
  label: string;
  kind?: FieldKind;
  options?: string[];
  required?: boolean;
}

interface ActionDef {
  label: string;
  status: string;
  outline?: boolean;
}

interface TabDef {
  key: string;
  label: string;
  path: string;
  writePerm: string;
  fields: FieldDef[];
  columns: { label: string; render: (row: Row) => string }[];
  actions: (row: Row) => ActionDef[];
}

interface Summary {
  activeHighRisk?: number;
  recordedPartograms?: number;
  ctgCategoryIII?: number;
  deliveriesCompleted?: number;
  pendingMtp?: number;
  pcpndtSubmitted?: number;
  nicuAdmitted?: number;
  kmcActive?: number;
  mcpPending?: number;
  transportRequested?: number;
  imnciReferred?: number;
  malnutritionEnrolled?: number;
  uipDue?: number;
  growthEntries?: number;
  doseChecks?: number;
}

const WRITE = 'maternalchild:write:case';
const PCPNDT_WRITE = 'maternalchild:manage:pcpndt';

const patientCol = (row: Row) => sliceId(row.patientId);
const statusCol = (row: Row) => String(row.status ?? '');

const TABS: TabDef[] = [
  {
    key: 'high-risk',
    label: 'High-risk pregnancy',
    path: '/maternal-child/high-risk',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'High-risk patient ID', required: true },
      { name: 'riskLevel', label: 'Risk level', required: true },
      { name: 'gravida', label: 'Gravida', kind: 'number' },
      { name: 'para', label: 'Para', kind: 'number' },
      { name: 'edd', label: 'EDD', kind: 'date' },
      { name: 'riskFactors', label: 'Risk factors', kind: 'textarea' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Risk level', render: (r) => String(r.riskLevel ?? '-') },
      { label: 'Gravida', render: (r) => String(r.gravida ?? '-') },
      { label: 'Para', render: (r) => String(r.para ?? '-') },
      { label: 'EDD', render: (r) => String(r.edd ?? '-') },
    ],
    actions: (r) =>
      r.status === 'ACTIVE'
        ? [
            { label: 'Mark delivered', status: 'DELIVERED' },
            { label: 'Close', status: 'CLOSED', outline: true },
          ]
        : [],
  },
  {
    key: 'partogram',
    label: 'Partogram',
    path: '/maternal-child/partograms',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Partogram patient ID', required: true },
      { name: 'admissionId', label: 'Admission ID' },
      { name: 'cervicalDilationCm', label: 'Cervical dilation (cm)', kind: 'number' },
      { name: 'fetalHeartRate', label: 'Fetal heart rate', kind: 'number' },
      { name: 'contractions', label: 'Contractions' },
      { name: 'recordedAt', label: 'Recorded at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Dilation (cm)', render: (r) => String(r.cervicalDilationCm ?? '-') },
      { label: 'FHR', render: (r) => String(r.fetalHeartRate ?? '-') },
      { label: 'Contractions', render: (r) => String(r.contractions ?? '-') },
    ],
    actions: (r) => (r.status === 'RECORDED' ? [{ label: 'Mark reviewed', status: 'REVIEWED' }] : []),
  },
  {
    key: 'ctg',
    label: 'CTG',
    path: '/maternal-child/ctg',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'CTG patient ID', required: true },
      { name: 'category', label: 'CTG category', kind: 'select', options: ['CATEGORY_I', 'CATEGORY_II', 'CATEGORY_III'], required: true },
      { name: 'traceSummary', label: 'Trace summary', kind: 'textarea' },
      { name: 'recordedAt', label: 'Recorded at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Category', render: (r) => String(r.category ?? '-') },
      { label: 'Trace summary', render: (r) => String(r.traceSummary ?? '-') },
    ],
    actions: (r) =>
      ['RECORDED', 'REVIEWED'].includes(String(r.status))
        ? [
            ...(r.status === 'RECORDED' ? [{ label: 'Mark reviewed', status: 'REVIEWED' }] : []),
            { label: 'Escalate', status: 'ESCALATED', outline: true },
          ]
        : [],
  },
  {
    key: 'deliveries',
    label: 'Deliveries',
    path: '/maternal-child/deliveries',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Delivery patient ID', required: true },
      { name: 'deliveryType', label: 'Delivery type', kind: 'select', options: ['NORMAL', 'ASSISTED', 'LSCS'], required: true },
      { name: 'outcome', label: 'Outcome' },
      { name: 'babySex', label: 'Baby sex' },
      { name: 'birthWeightG', label: 'Birth weight (g)', kind: 'number' },
      { name: 'deliveredAt', label: 'Delivered at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Type', render: (r) => String(r.deliveryType ?? '-') },
      { label: 'Outcome', render: (r) => String(r.outcome ?? '-') },
      { label: 'Baby sex', render: (r) => String(r.babySex ?? '-') },
      { label: 'Birth weight (g)', render: (r) => String(r.birthWeightG ?? '-') },
    ],
    actions: (r) => (r.status === 'COMPLETED' ? [{ label: 'Refer', status: 'REFERRED', outline: true }] : []),
  },
  {
    key: 'mtp',
    label: 'MTP',
    path: '/maternal-child/mtp',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'MTP patient ID', required: true },
      { name: 'gestationWeeks', label: 'Gestation weeks', kind: 'number', required: true },
      { name: 'approvalRef', label: 'Approval reference' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Gestation weeks', render: (r) => String(r.gestationWeeks ?? '-') },
      { label: 'Approval ref', render: (r) => String(r.approvalRef ?? '-') },
      { label: 'Approved by', render: (r) => sliceId(r.approvedBy) },
    ],
    actions: (r) => {
      if (r.status === 'PENDING') {
        return [
          { label: 'Approve', status: 'APPROVED' },
          { label: 'Reject', status: 'REJECTED', outline: true },
        ];
      }
      if (r.status === 'APPROVED') return [{ label: 'Complete', status: 'COMPLETED' }];
      return [];
    },
  },
  {
    key: 'pcpndt',
    label: 'PCPNDT',
    path: '/maternal-child/pcpndt-forms',
    writePerm: PCPNDT_WRITE,
    fields: [
      { name: 'patientId', label: 'PCPNDT patient ID', required: true },
      { name: 'formType', label: 'Form type', kind: 'select', options: ['F', 'III'], required: true },
      { name: 'registrationNo', label: 'Registration number' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Form type', render: (r) => String(r.formType ?? '-') },
      { label: 'Registration no', render: (r) => String(r.registrationNo ?? '-') },
      { label: 'Submitted at', render: (r) => String(r.submittedAt ?? '-') },
    ],
    actions: (r) => {
      if (r.status === 'DRAFT') return [{ label: 'Submit', status: 'SUBMITTED' }];
      if (r.status === 'SUBMITTED') return [{ label: 'Accept', status: 'ACCEPTED' }];
      return [];
    },
  },
  {
    key: 'nicu',
    label: 'NICU',
    path: '/maternal-child/nicu',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'NICU patient ID' },
      { name: 'babyName', label: 'Baby name' },
      { name: 'birthWeightG', label: 'Birth weight (g)', kind: 'number' },
      { name: 'gestationWeeks', label: 'Gestation weeks', kind: 'number' },
      { name: 'nicuLevel', label: 'NICU level', kind: 'select', options: ['SNCU', 'NICU_LEVEL_II', 'NICU_LEVEL_III'], required: true },
      { name: 'admittedAt', label: 'Admitted at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Baby', render: (r) => String(r.babyName ?? '-') },
      { label: 'Patient', render: patientCol },
      { label: 'Level', render: (r) => String(r.nicuLevel ?? '-') },
      { label: 'Birth weight (g)', render: (r) => String(r.birthWeightG ?? '-') },
    ],
    actions: (r) =>
      r.status === 'ADMITTED'
        ? [
            { label: 'Discharge', status: 'DISCHARGED' },
            { label: 'Transfer', status: 'TRANSFERRED', outline: true },
          ]
        : [],
  },
  {
    key: 'kmc',
    label: 'KMC',
    path: '/maternal-child/kmc',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'KMC patient ID' },
      { name: 'motherName', label: 'Mother name' },
      { name: 'hoursPerDay', label: 'KMC hours per day', kind: 'number' },
      { name: 'recordedAt', label: 'Recorded at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Mother', render: (r) => String(r.motherName ?? '-') },
      { label: 'Patient', render: patientCol },
      { label: 'Hours per day', render: (r) => String(r.hoursPerDay ?? '-') },
    ],
    actions: (r) => (r.status === 'ACTIVE' ? [{ label: 'Complete', status: 'COMPLETED' }] : []),
  },
  {
    key: 'mcp',
    label: 'MCP card',
    path: '/maternal-child/mcp-cards',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'MCP patient ID', required: true },
      { name: 'milestone', label: 'MCP milestone', required: true },
      { name: 'dueDate', label: 'Due date', kind: 'date' },
      { name: 'completed', label: 'Completed', kind: 'checkbox' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Milestone', render: (r) => String(r.milestone ?? '-') },
      { label: 'Due date', render: (r) => String(r.dueDate ?? '-') },
      { label: 'Completed', render: (r) => (r.completed ? 'Yes' : 'No') },
    ],
    actions: (r) => (r.status === 'PENDING' ? [{ label: 'Mark completed', status: 'COMPLETED' }] : []),
  },
  {
    key: 'transport',
    label: 'Referral transport',
    path: '/maternal-child/referral-transport',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Transport patient ID' },
      { name: 'fromFacility', label: 'From facility' },
      { name: 'toFacility', label: 'To facility', required: true },
      { name: 'reason', label: 'Transport reason', kind: 'textarea' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'From', render: (r) => String(r.fromFacility ?? '-') },
      { label: 'To', render: (r) => String(r.toFacility ?? '-') },
      { label: 'Reason', render: (r) => String(r.reason ?? '-') },
    ],
    actions: (r) => {
      if (r.status === 'REQUESTED') return [{ label: 'Dispatch', status: 'DISPATCHED' }];
      if (r.status === 'DISPATCHED') return [{ label: 'Complete', status: 'COMPLETED' }];
      return [];
    },
  },
  {
    key: 'imnci',
    label: 'IMNCI',
    path: '/maternal-child/imnci',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'IMNCI patient ID', required: true },
      { name: 'ageMonths', label: 'Age (months)', kind: 'number' },
      { name: 'dangerSigns', label: 'Danger signs', kind: 'textarea' },
      { name: 'classification', label: 'IMNCI classification' },
      { name: 'assessedAt', label: 'Assessed at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Age (months)', render: (r) => String(r.ageMonths ?? '-') },
      { label: 'Danger signs', render: (r) => String(r.dangerSigns ?? '-') },
      { label: 'Classification', render: (r) => String(r.classification ?? '-') },
    ],
    actions: (r) => (r.status === 'COMPLETED' ? [{ label: 'Refer', status: 'REFERRED', outline: true }] : []),
  },
  {
    key: 'malnutrition',
    label: 'Malnutrition',
    path: '/maternal-child/malnutrition',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Malnutrition patient ID', required: true },
      { name: 'grade', label: 'Malnutrition grade', kind: 'select', options: ['SAM', 'MAM'], required: true },
      { name: 'weightForHeight', label: 'Weight for height' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Grade', render: (r) => String(r.grade ?? '-') },
      { label: 'Weight for height', render: (r) => String(r.weightForHeight ?? '-') },
    ],
    actions: (r) => {
      if (r.status === 'ENROLLED') {
        return [
          { label: 'Follow up', status: 'FOLLOW_UP', outline: true },
          { label: 'Discharge', status: 'DISCHARGED' },
        ];
      }
      if (r.status === 'FOLLOW_UP') return [{ label: 'Discharge', status: 'DISCHARGED' }];
      return [];
    },
  },
  {
    key: 'uip',
    label: 'UIP',
    path: '/maternal-child/uip',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'UIP patient ID', required: true },
      { name: 'vaccineCode', label: 'Vaccine code', required: true },
      { name: 'doseNumber', label: 'Dose number', kind: 'number', required: true },
      { name: 'aefi', label: 'AEFI reported', kind: 'checkbox' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Vaccine', render: (r) => String(r.vaccineCode ?? '-') },
      { label: 'Dose', render: (r) => String(r.doseNumber ?? '-') },
      { label: 'AEFI', render: (r) => (r.aefi ? 'Yes' : 'No') },
    ],
    actions: (r) =>
      r.status === 'DUE'
        ? [
            { label: 'Mark administered', status: 'ADMINISTERED' },
            { label: 'Mark missed', status: 'MISSED', outline: true },
          ]
        : [],
  },
  {
    key: 'growth',
    label: 'Growth',
    path: '/maternal-child/growth',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Growth patient ID', required: true },
      { name: 'ageMonths', label: 'Growth age (months)', kind: 'number', required: true },
      { name: 'weightKg', label: 'Weight (kg)', kind: 'number', required: true },
      { name: 'heightCm', label: 'Height (cm)', kind: 'number' },
      { name: 'recordedAt', label: 'Recorded at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Age (months)', render: (r) => String(r.ageMonths ?? '-') },
      { label: 'Weight (kg)', render: (r) => String(r.weightKg ?? '-') },
      { label: 'Height (cm)', render: (r) => String(r.heightCm ?? '-') },
    ],
    actions: () => [],
  },
  {
    key: 'paediatric-dose',
    label: 'Paediatric dose',
    path: '/maternal-child/paediatric-dose',
    writePerm: WRITE,
    fields: [
      { name: 'patientId', label: 'Dose patient ID', required: true },
      { name: 'drugName', label: 'Drug name', required: true },
      { name: 'weightKg', label: 'Dose weight (kg)', kind: 'number', required: true },
      { name: 'calculatedDose', label: 'Calculated dose' },
      { name: 'checkedAt', label: 'Checked at', kind: 'datetime' },
    ],
    columns: [
      { label: 'Patient', render: patientCol },
      { label: 'Drug', render: (r) => String(r.drugName ?? '-') },
      { label: 'Weight (kg)', render: (r) => String(r.weightKg ?? '-') },
      { label: 'Calculated dose', render: (r) => String(r.calculatedDose ?? '-') },
    ],
    actions: (r) => (r.status === 'CHECKED' ? [{ label: 'Override', status: 'OVERRIDDEN', outline: true }] : []),
  },
];

function sliceId(value: unknown): string {
  return typeof value === 'string' && value.length > 0 ? value.slice(0, 8) : '-';
}

function defaultForm(tab: TabDef): Record<string, string | boolean> {
  const form: Record<string, string | boolean> = {};
  for (const field of tab.fields) {
    if (field.kind === 'checkbox') form[field.name] = false;
    else if (field.kind === 'select') form[field.name] = field.options?.[0] ?? '';
    else form[field.name] = '';
  }
  return form;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'COMPLETED', 'APPROVED', 'ACCEPTED', 'REVIEWED', 'ADMINISTERED', 'CHECKED', 'DISPATCHED'].includes(upper)) {
    return 'success';
  }
  if (['CLOSED', 'REFERRED', 'REJECTED', 'ESCALATED', 'TRANSFERRED', 'MISSED', 'DISCHARGED', 'OVERRIDDEN'].includes(upper)) {
    return 'critical';
  }
  if (['PENDING', 'DRAFT', 'DUE', 'REQUESTED', 'ENROLLED', 'FOLLOW_UP', 'ADMITTED', 'RECORDED', 'SUBMITTED'].includes(upper)) {
    return 'warning';
  }
  return 'neutral';
}

function requiredFilled(tab: TabDef, form: Record<string, string | boolean>): boolean {
  return tab.fields
    .filter((f) => f.required)
    .every((f) => (typeof form[f.name] === 'boolean' ? true : String(form[f.name] ?? '').trim().length > 0));
}

export function MaternalChildWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState(TABS[0].key);
  const [lists, setLists] = useState<Record<string, Row[]>>({});
  const [forms, setForms] = useState<Record<string, Record<string, string | boolean>>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [mtpApprover, setMtpApprover] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [summaryResult, ...rows] = await Promise.all([
        apiFetch<Summary>('/maternal-child/summary').catch(() => null),
        ...TABS.map((def) => apiFetch<Row[]>(def.path).catch(() => [] as Row[])),
      ]);
      const next: Record<string, Row[]> = {};
      TABS.forEach((def, index) => {
        const value = rows[index];
        next[def.key] = Array.isArray(value) ? value : [];
      });
      setLists(next);
      setSummary(summaryResult);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load maternal and child health workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['maternalchild'], load);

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

  async function create(def: TabDef) {
    const form = forms[def.key] ?? defaultForm(def);
    const body: Record<string, unknown> = {};
    for (const field of def.fields) {
      const raw = form[field.name];
      if (field.kind === 'checkbox') body[field.name] = Boolean(raw);
      else if (field.kind === 'number') body[field.name] = String(raw ?? '').trim() === '' ? null : Number(raw);
      else if (field.kind === 'datetime') body[field.name] = raw ? new Date(String(raw)).toISOString() : null;
      else body[field.name] = String(raw ?? '').trim() === '' ? null : raw;
    }
    const ok = await act(def.path, def.key, body);
    if (ok) {
      setForms((prev) => ({ ...prev, [def.key]: defaultForm(def) }));
      setNotice(`${def.label} saved.`);
    }
  }

  async function runAction(def: TabDef, row: Row, action: ActionDef) {
    const body: Record<string, unknown> = { status: action.status };
    if (def.key === 'mtp' && action.status === 'APPROVED') body.approvedBy = mtpApprover.trim();
    const ok = await act(`${def.path}/${String(row.id)}/status`, `${def.key}-${String(row.id)}`, body, 'PATCH');
    if (ok) setNotice(`${def.label} updated to ${action.status}.`);
  }

  const cards = summary
    ? [
        { label: 'Active high-risk', value: String(summary.activeHighRisk ?? 0) },
        { label: 'CTG category III', value: String(summary.ctgCategoryIII ?? 0) },
        { label: 'Deliveries completed', value: String(summary.deliveriesCompleted ?? 0) },
        { label: 'Pending MTP', value: String(summary.pendingMtp ?? 0) },
        { label: 'NICU admitted', value: String(summary.nicuAdmitted ?? 0) },
        { label: 'KMC active', value: String(summary.kmcActive ?? 0) },
        { label: 'UIP due', value: String(summary.uipDue ?? 0) },
        { label: 'Growth entries', value: String(summary.growthEntries ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Maternal, Newborn & Child Health')}
        description="India maternal, newborn and child health: high-risk pregnancy, partogram, CTG, deliveries, MTP, PCPNDT, NICU, KMC, MCP card, referral transport, IMNCI, malnutrition, UIP, growth and paediatric dose checks."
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
            {TABS.map((def) => (
              <TabsTrigger key={def.key} value={def.key}>
                {def.label}
              </TabsTrigger>
            ))}
          </TabsList>

          {TABS.map((def) => {
            const rows = lists[def.key] ?? [];
            const form = forms[def.key] ?? defaultForm(def);
            const canCreate = requiredFilled(def, form);
            return (
              <TabsContent key={def.key} value={def.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    {def.key === 'mtp' ? (
                      <div style={{ marginBottom: 10 }}>
                        <Input label="MTP approver user ID" value={mtpApprover} onChange={(e) => setMtpApprover(e.target.value)} />
                      </div>
                    ) : null}
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {def.columns.map((col) => (
                            <TableHead key={col.label}>{col.label}</TableHead>
                          ))}
                          <TableHead>Status</TableHead>
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {rows.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={def.columns.length + 2}>No {def.label.toLowerCase()} records.</TableCell>
                          </TableRow>
                        ) : null}
                        {rows.map((row) => (
                          <TableRow key={String(row.id)}>
                            {def.columns.map((col) => (
                              <TableCell key={col.label}>{col.render(row)}</TableCell>
                            ))}
                            <TableCell>
                              <Badge variant={statusTone(statusCol(row))}>{statusCol(row)}</Badge>
                            </TableCell>
                            <TableCell>
                              <Can anyOf={def.writePerm}>
                                <div style={{ display: 'flex', gap: 6 }}>
                                  {def.actions(row).map((action) => {
                                    const needsApprover = def.key === 'mtp' && action.status === 'APPROVED';
                                    return (
                                      <Button
                                        key={action.label}
                                        size="sm"
                                        variant={action.outline ? 'outline' : undefined}
                                        disabled={busy === `${def.key}-${String(row.id)}` || (needsApprover && !mtpApprover.trim())}
                                        onClick={() => void runAction(def, row, action)}
                                      >
                                        {action.label}
                                      </Button>
                                    );
                                  })}
                                </div>
                              </Can>
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </ContentPanel>

                  <Can anyOf={def.writePerm}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New {def.label.toLowerCase()} record</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {def.fields.map((field) => {
                            const value = form[field.name];
                            if (field.kind === 'checkbox') {
                              return (
                                <label key={field.name} style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                                  <input
                                    type="checkbox"
                                    checked={Boolean(value)}
                                    onChange={(e) => setForms((prev) => ({ ...prev, [def.key]: { ...form, [field.name]: e.target.checked } }))}
                                  />
                                  {field.label}
                                </label>
                              );
                            }
                            if (field.kind === 'select') {
                              return (
                                <Select
                                  key={field.name}
                                  label={field.label}
                                  value={String(value ?? '')}
                                  onChange={(e) => setForms((prev) => ({ ...prev, [def.key]: { ...form, [field.name]: e.target.value } }))}
                                >
                                  {(field.options ?? []).map((option) => (
                                    <option key={option} value={option}>
                                      {option}
                                    </option>
                                  ))}
                                </Select>
                              );
                            }
                            if (field.kind === 'textarea') {
                              return (
                                <Textarea
                                  key={field.name}
                                  aria-label={field.label}
                                  rows={2}
                                  value={String(value ?? '')}
                                  onChange={(e) => setForms((prev) => ({ ...prev, [def.key]: { ...form, [field.name]: e.target.value } }))}
                                />
                              );
                            }
                            const type =
                              field.kind === 'number'
                                ? 'number'
                                : field.kind === 'date'
                                  ? 'date'
                                  : field.kind === 'datetime'
                                    ? 'datetime-local'
                                    : 'text';
                            return (
                              <Input
                                key={field.name}
                                label={field.label}
                                type={type}
                                value={String(value ?? '')}
                                onChange={(e) => setForms((prev) => ({ ...prev, [def.key]: { ...form, [field.name]: e.target.value } }))}
                              />
                            );
                          })}
                        </div>
                        <div>
                          <Button disabled={busy === def.key || !canCreate} onClick={() => void create(def)}>
                            Create {def.label.toLowerCase()} record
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
