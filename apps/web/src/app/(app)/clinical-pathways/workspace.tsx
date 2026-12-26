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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type Row = Record<string, unknown>;

interface FieldDef {
  key: string;
  label: string;
  type?: 'number' | 'select';
  options?: string[];
  required?: boolean;
  defaultValue?: string;
}

interface ColumnDef {
  key: string;
  label: string;
}

interface StatusAction {
  label: string;
  status: string;
  from?: string[];
}

interface EntityConfig {
  key: string;
  tab: string;
  path: string;
  columns: ColumnDef[];
  fields: FieldDef[];
  createLabel: string;
  createNotice: string;
  actions: StatusAction[];
  actionPermission: string;
}

const WRITE = 'clinicalpath:write:case';
const APPROVE = 'clinicalpath:approve:pathway';

const ENTITIES: EntityConfig[] = [
  {
    key: 'pathways',
    tab: 'Pathways',
    path: '/clinical-path/pathways',
    columns: [
      { key: 'pathwayCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'specialty', label: 'Specialty' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'pathwayCode', label: 'Pathway code', required: true },
      { key: 'name', label: 'Pathway name', required: true },
      { key: 'specialty', label: 'Specialty' },
      { key: 'version', label: 'Version' },
    ],
    createLabel: 'Create pathway',
    createNotice: 'Pathway created.',
    actions: [
      { label: 'Activate', status: 'ACTIVE', from: ['DRAFT'] },
      { label: 'Retire', status: 'RETIRED', from: ['DRAFT', 'ACTIVE'] },
    ],
    actionPermission: APPROVE,
  },
  {
    key: 'steps',
    tab: 'Steps',
    path: '/clinical-path/pathway-steps',
    columns: [
      { key: 'stepOrder', label: 'Order' },
      { key: 'stepName', label: 'Step' },
      { key: 'description', label: 'Description' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'pathwayId', label: 'Pathway ID' },
      { key: 'stepOrder', label: 'Step order', type: 'number', required: true },
      { key: 'stepName', label: 'Step name', required: true },
      { key: 'description', label: 'Step description' },
    ],
    createLabel: 'Create step',
    createNotice: 'Step created.',
    actions: [
      { label: 'Deactivate', status: 'INACTIVE', from: ['ACTIVE'] },
      { label: 'Activate', status: 'ACTIVE', from: ['INACTIVE'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'orderSets',
    tab: 'Order sets',
    path: '/clinical-path/order-sets',
    columns: [
      { key: 'code', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'specialty', label: 'Specialty' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'code', label: 'Order set code', required: true },
      { key: 'name', label: 'Order set name', required: true },
      { key: 'specialty', label: 'Order set specialty' },
    ],
    createLabel: 'Create order set',
    createNotice: 'Order set created.',
    actions: [
      { label: 'Activate', status: 'ACTIVE', from: ['DRAFT'] },
      { label: 'Retire', status: 'RETIRED', from: ['DRAFT', 'ACTIVE'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'lines',
    tab: 'Lines',
    path: '/clinical-path/order-set-lines',
    columns: [
      { key: 'orderType', label: 'Type' },
      { key: 'itemName', label: 'Item' },
      { key: 'dose', label: 'Dose' },
      { key: 'route', label: 'Route' },
      { key: 'frequency', label: 'Frequency' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'orderSetTemplateId', label: 'Order set template ID' },
      {
        key: 'orderType',
        label: 'Order type',
        type: 'select',
        options: ['DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET', 'REFERRAL'],
        defaultValue: 'DRUG',
        required: true,
      },
      { key: 'itemName', label: 'Item name', required: true },
      { key: 'dose', label: 'Dose' },
      { key: 'route', label: 'Route' },
      { key: 'frequency', label: 'Frequency' },
    ],
    createLabel: 'Create line',
    createNotice: 'Order set line created.',
    actions: [
      { label: 'Deactivate', status: 'INACTIVE', from: ['ACTIVE'] },
      { label: 'Activate', status: 'ACTIVE', from: ['INACTIVE'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'cdsRules',
    tab: 'CDS rules',
    path: '/clinical-path/cds-rules',
    columns: [
      { key: 'ruleCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'triggerType', label: 'Trigger' },
      { key: 'severity', label: 'Severity' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'ruleCode', label: 'Rule code', required: true },
      { key: 'name', label: 'Rule name', required: true },
      { key: 'triggerType', label: 'Trigger type' },
      { key: 'conditionSummary', label: 'Condition summary' },
      { key: 'actionSummary', label: 'Action summary' },
      {
        key: 'severity',
        label: 'Severity',
        type: 'select',
        options: ['INFO', 'WARNING', 'CRITICAL'],
        defaultValue: 'INFO',
      },
    ],
    createLabel: 'Create CDS rule',
    createNotice: 'CDS rule created.',
    actions: [
      { label: 'Activate', status: 'ACTIVE', from: ['DRAFT'] },
      { label: 'Retire', status: 'RETIRED', from: ['DRAFT', 'ACTIVE'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'overrides',
    tab: 'Overrides',
    path: '/clinical-path/cds-overrides',
    columns: [
      { key: 'patientId', label: 'Patient' },
      { key: 'cdsRuleId', label: 'CDS rule' },
      { key: 'overrideReason', label: 'Reason' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'patientId', label: 'Patient ID' },
      { key: 'cdsRuleId', label: 'CDS rule ID' },
      { key: 'overrideReason', label: 'Override reason' },
    ],
    createLabel: 'Log override',
    createNotice: 'CDS override logged.',
    actions: [{ label: 'Mark reviewed', status: 'REVIEWED', from: ['LOGGED'] }],
    actionPermission: WRITE,
  },
  {
    key: 'safetyCases',
    tab: 'Safety cases',
    path: '/clinical-path/safety-cases',
    columns: [
      { key: 'caseCode', label: 'Code' },
      { key: 'title', label: 'Title' },
      { key: 'hazardSummary', label: 'Hazard summary' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'caseCode', label: 'Case code', required: true },
      { key: 'title', label: 'Case title', required: true },
      { key: 'hazardSummary', label: 'Hazard summary' },
      { key: 'mitigation', label: 'Mitigation' },
    ],
    createLabel: 'Create safety case',
    createNotice: 'Safety case created.',
    actions: [
      { label: 'Approve', status: 'APPROVED', from: ['DRAFT'] },
      { label: 'Retire', status: 'RETIRED', from: ['DRAFT', 'APPROVED'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'hazards',
    tab: 'Hazards',
    path: '/clinical-path/hazards',
    columns: [
      { key: 'hazardCode', label: 'Code' },
      { key: 'description', label: 'Description' },
      { key: 'severity', label: 'Severity' },
      { key: 'likelihood', label: 'Likelihood' },
      { key: 'riskScore', label: 'Risk score' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'hazardCode', label: 'Hazard code', required: true },
      { key: 'description', label: 'Hazard description' },
      { key: 'severity', label: 'Hazard severity', type: 'select', options: ['LOW', 'MEDIUM', 'HIGH'], defaultValue: 'MEDIUM' },
      { key: 'likelihood', label: 'Likelihood', type: 'select', options: ['RARE', 'UNLIKELY', 'POSSIBLE', 'LIKELY'], defaultValue: 'POSSIBLE' },
      { key: 'riskScore', label: 'Risk score', type: 'number' },
      { key: 'owner', label: 'Owner' },
    ],
    createLabel: 'Create hazard',
    createNotice: 'Hazard logged.',
    actions: [
      { label: 'Mitigate', status: 'MITIGATED', from: ['OPEN'] },
      { label: 'Close', status: 'CLOSED', from: ['OPEN', 'MITIGATED'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'pms',
    tab: 'PMS',
    path: '/clinical-path/pms',
    columns: [
      { key: 'productOrModule', label: 'Product / module' },
      { key: 'period', label: 'Period' },
      { key: 'adverseEvents', label: 'Adverse events' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'productOrModule', label: 'Product or module', required: true },
      { key: 'period', label: 'Period', required: true },
      { key: 'adverseEvents', label: 'Adverse events', type: 'number' },
    ],
    createLabel: 'Create PMS record',
    createNotice: 'PMS record created.',
    actions: [
      { label: 'Submit', status: 'SUBMITTED', from: ['DRAFT'] },
      { label: 'Mark reviewed', status: 'REVIEWED', from: ['DRAFT', 'SUBMITTED'] },
    ],
    actionPermission: WRITE,
  },
  {
    key: 'noteTemplates',
    tab: 'Note templates',
    path: '/clinical-path/note-templates',
    columns: [
      { key: 'templateCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'specialty', label: 'Specialty' },
      { key: 'languageCode', label: 'Language' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'templateCode', label: 'Template code', required: true },
      { key: 'name', label: 'Template name', required: true },
      { key: 'specialty', label: 'Template specialty' },
      { key: 'languageCode', label: 'Language code', defaultValue: 'en' },
    ],
    createLabel: 'Create note template',
    createNotice: 'Note template created.',
    actions: [
      { label: 'Activate', status: 'ACTIVE', from: ['DRAFT'] },
      { label: 'Retire', status: 'RETIRED', from: ['DRAFT', 'ACTIVE'] },
    ],
    actionPermission: WRITE,
  },
];

const EMPTY_FORM = '';

function initialForm(entity: EntityConfig): Record<string, string> {
  const form: Record<string, string> = {};
  for (const field of entity.fields) form[field.key] = field.defaultValue ?? EMPTY_FORM;
  return form;
}

function initialForms(): Record<string, Record<string, string>> {
  const forms: Record<string, Record<string, string>> = {};
  for (const entity of ENTITIES) forms[entity.key] = initialForm(entity);
  return forms;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'APPROVED', 'REVIEWED', 'CLOSED', 'MITIGATED'].includes(upper)) return 'success';
  if (['RETIRED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['DRAFT', 'OPEN', 'LOGGED'].includes(upper)) return 'warning';
  if (['SUBMITTED'].includes(upper)) return 'information';
  return 'neutral';
}

interface Summary {
  activePathways?: number;
  activeOrderSets?: number;
  activeCdsRules?: number;
  loggedOverrides?: number;
  approvedSafetyCases?: number;
  openHazards?: number;
  submittedPms?: number;
  activeNoteTemplates?: number;
}

function payloadFor(entity: EntityConfig, form: Record<string, string>): Record<string, unknown> {
  const payload: Record<string, unknown> = {};
  for (const field of entity.fields) {
    const raw = (form[field.key] ?? '').trim();
    if (raw === '') {
      payload[field.key] = null;
    } else {
      payload[field.key] = field.type === 'number' ? Number(raw) : raw;
    }
  }
  return payload;
}

function formReady(entity: EntityConfig, form: Record<string, string>): boolean {
  return entity.fields.every((field) => !field.required || (form[field.key] ?? '').trim() !== '');
}

export function ClinicalPathwaysWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState(ENTITIES[0].key);
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(initialForms);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [lists, sum] = await Promise.all([
        Promise.all(ENTITIES.map((entity) => apiFetch<Row[]>(entity.path).catch(() => [] as Row[]))),
        apiFetch<Summary>('/clinical-path/summary').catch(() => null),
      ]);
      const next: Record<string, Row[]> = {};
      ENTITIES.forEach((entity, index) => {
        const list = lists[index];
        next[entity.key] = Array.isArray(list) ? list : [];
      });
      setRows(next);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load clinical pathways workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['clinicalpath'], load);

  async function createRow(entity: EntityConfig) {
    const key = `create-${entity.key}`;
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(entity.path, { method: 'POST', body: JSON.stringify(payloadFor(entity, forms[entity.key])) });
      setForms((prev) => ({ ...prev, [entity.key]: initialForm(entity) }));
      await load();
      setNotice(entity.createNotice);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  async function updateStatus(entity: EntityConfig, row: Row, status: string) {
    const key = `status-${entity.key}-${String(row.id)}`;
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`${entity.path}/${String(row.id)}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      await load();
      setNotice(`Status updated to ${status}.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  const cards = summary
    ? [
        { label: 'Active pathways', value: String(summary.activePathways ?? 0) },
        { label: 'Active order sets', value: String(summary.activeOrderSets ?? 0) },
        { label: 'Active CDS rules', value: String(summary.activeCdsRules ?? 0) },
        { label: 'Logged overrides', value: String(summary.loggedOverrides ?? 0) },
        { label: 'Approved safety cases', value: String(summary.approvedSafetyCases ?? 0) },
        { label: 'Open hazards', value: String(summary.openHazards ?? 0) },
        { label: 'Active note templates', value: String(summary.activeNoteTemplates ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Clinical Pathways, Order Sets & Safety')}
        description="Clinical pathways, order sets, CDS rules and overrides, safety cases, hazard log, post-market surveillance and note templates."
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
            {ENTITIES.map((entity) => (
              <TabsTrigger key={entity.key} value={entity.key}>
                {entity.tab}
              </TabsTrigger>
            ))}
          </TabsList>

          {ENTITIES.map((entity) => {
            const list = rows[entity.key] ?? [];
            const form = forms[entity.key] ?? initialForm(entity);
            return (
              <TabsContent key={entity.key} value={entity.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {entity.columns.map((column) => (
                            <TableHead key={column.key}>{column.label}</TableHead>
                          ))}
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {list.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={entity.columns.length + 1}>No records.</TableCell>
                          </TableRow>
                        ) : null}
                        {list.map((row) => (
                          <TableRow key={String(row.id)}>
                            {entity.columns.map((column) => (
                              <TableCell key={column.key}>
                                {column.key === 'status' ? (
                                  <Badge variant={statusTone(String(row.status ?? ''))}>{String(row.status ?? '')}</Badge>
                                ) : row[column.key] === null || row[column.key] === undefined || row[column.key] === '' ? (
                                  '-'
                                ) : (
                                  String(row[column.key])
                                )}
                              </TableCell>
                            ))}
                            <TableCell>
                              <Can anyOf={entity.actionPermission}>
                                <div style={{ display: 'flex', gap: 6 }}>
                                  {entity.actions
                                    .filter((action) => !action.from || action.from.includes(String(row.status)))
                                    .map((action) => (
                                      <Button
                                        key={action.label}
                                        size="sm"
                                        variant={action.status === 'RETIRED' || action.status === 'INACTIVE' ? 'outline' : undefined}
                                        disabled={busy === `status-${entity.key}-${String(row.id)}`}
                                        onClick={() => void updateStatus(entity, row, action.status)}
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

                  <Can anyOf={WRITE}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{entity.createLabel}</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {entity.fields.map((field) =>
                            field.type === 'select' ? (
                              <Select
                                key={field.key}
                                label={field.label}
                                value={form[field.key] ?? ''}
                                onChange={(e) => setForms({ ...forms, [entity.key]: { ...form, [field.key]: e.target.value } })}
                              >
                                {(field.options ?? []).map((option) => (
                                  <option key={option} value={option}>
                                    {option}
                                  </option>
                                ))}
                              </Select>
                            ) : (
                              <Input
                                key={field.key}
                                label={field.label}
                                type={field.type === 'number' ? 'number' : 'text'}
                                value={form[field.key] ?? ''}
                                onChange={(e) => setForms({ ...forms, [entity.key]: { ...form, [field.key]: e.target.value } })}
                              />
                            ),
                          )}
                        </div>
                        <div>
                          <Button
                            disabled={busy === `create-${entity.key}` || !formReady(entity, form)}
                            onClick={() => void createRow(entity)}
                          >
                            {entity.createLabel}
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
