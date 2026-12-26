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

interface ColumnDef {
  key: string;
  label: string;
}

interface FieldDef {
  key: string;
  label: string;
  type?: 'text' | 'number' | 'select';
  options?: string[];
  defaultValue?: string;
  required?: boolean;
  valueType?: 'string' | 'number' | 'boolean';
}

interface Transition {
  label: string;
  status: string;
}

interface ResourceDef {
  key: string;
  endpoint: string;
  sectionTitle: string;
  singular: string;
  createLabel: string;
  writePerm: string;
  actionPerm?: string;
  columns: ColumnDef[];
  fields: FieldDef[];
  transitions: Record<string, Transition[]>;
}

interface Summary {
  [key: string]: number | undefined;
}

const DEFINITION_TRANSITIONS: Record<string, Transition[]> = {
  DRAFT: [
    { label: 'Activate', status: 'ACTIVE' },
    { label: 'Retire', status: 'RETIRED' },
  ],
  ACTIVE: [{ label: 'Retire', status: 'RETIRED' }],
};

const RESOURCES: ResourceDef[] = [
  {
    key: 'forms',
    endpoint: '/designer/forms',
    sectionTitle: 'Form designs',
    singular: 'Form',
    createLabel: 'Create form',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'formCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'formCode', label: 'Form code', required: true },
      { key: 'name', label: 'Form name', required: true },
      { key: 'layoutJson', label: 'Layout JSON' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'fields',
    endpoint: '/designer/fields',
    sectionTitle: 'Form fields',
    singular: 'Field',
    createLabel: 'Create field',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'fieldKey', label: 'Key' },
      { key: 'label', label: 'Label' },
      { key: 'fieldType', label: 'Type' },
      { key: 'required', label: 'Required' },
      { key: 'position', label: 'Position' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'formId', label: 'Form ID' },
      { key: 'fieldKey', label: 'Field key', required: true },
      { key: 'label', label: 'Field label', required: true },
      { key: 'fieldType', label: 'Field type', defaultValue: 'TEXT', required: true },
      { key: 'required', label: 'Required', type: 'select', options: ['false', 'true'], defaultValue: 'false', valueType: 'boolean' },
      { key: 'position', label: 'Position', type: 'number', defaultValue: '0', valueType: 'number' },
    ],
    transitions: {
      ACTIVE: [{ label: 'Deactivate', status: 'INACTIVE' }],
      INACTIVE: [{ label: 'Activate', status: 'ACTIVE' }],
    },
  },
  {
    key: 'rules',
    endpoint: '/designer/rules',
    sectionTitle: 'Rule designs',
    singular: 'Rule',
    createLabel: 'Create rule',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'ruleCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'expression', label: 'Expression' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'ruleCode', label: 'Rule code', required: true },
      { key: 'name', label: 'Rule name', required: true },
      { key: 'expression', label: 'Rule expression' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'prints',
    endpoint: '/designer/prints',
    sectionTitle: 'Print layouts',
    singular: 'Print layout',
    createLabel: 'Create print layout',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'layoutCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'paperSize', label: 'Paper size' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'layoutCode', label: 'Layout code', required: true },
      { key: 'name', label: 'Layout name', required: true },
      { key: 'htmlTemplate', label: 'HTML template' },
      { key: 'paperSize', label: 'Paper size', defaultValue: 'A4' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'workflows',
    endpoint: '/designer/workflows',
    sectionTitle: 'Workflow graphs',
    singular: 'Workflow',
    createLabel: 'Create workflow',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'graphCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'nodesJson', label: 'Nodes' },
      { key: 'edgesJson', label: 'Edges' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'graphCode', label: 'Graph code', required: true },
      { key: 'name', label: 'Workflow name', required: true },
      { key: 'nodesJson', label: 'Nodes JSON' },
      { key: 'edgesJson', label: 'Edges JSON' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'versions',
    endpoint: '/designer/versions',
    sectionTitle: 'Artifact versions',
    singular: 'Version',
    createLabel: 'Create version',
    writePerm: 'designer:write:studio',
    actionPerm: 'designer:publish:artifact',
    columns: [
      { key: 'artifactType', label: 'Artifact type' },
      { key: 'artifactCode', label: 'Artifact code' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
      { key: 'publishedAt', label: 'Published at' },
    ],
    fields: [
      { key: 'artifactType', label: 'Artifact type', defaultValue: 'FORM', required: true },
      { key: 'artifactCode', label: 'Artifact code', required: true },
      { key: 'version', label: 'Artifact version', type: 'number', defaultValue: '1', required: true, valueType: 'number' },
    ],
    transitions: {
      DRAFT: [{ label: 'Publish', status: 'PUBLISHED' }],
      PUBLISHED: [{ label: 'Roll back', status: 'ROLLED_BACK' }],
      ROLLED_BACK: [{ label: 'Publish', status: 'PUBLISHED' }],
    },
  },
  {
    key: 'previews',
    endpoint: '/designer/previews',
    sectionTitle: 'Preview runs',
    singular: 'Preview',
    createLabel: 'Run preview',
    writePerm: 'designer:write:studio',
    columns: [
      { key: 'artifactType', label: 'Artifact type' },
      { key: 'artifactCode', label: 'Artifact code' },
      { key: 'status', label: 'Status' },
      { key: 'ranAt', label: 'Ran at' },
    ],
    fields: [
      { key: 'artifactType', label: 'Artifact type', defaultValue: 'FORM', required: true },
      { key: 'artifactCode', label: 'Artifact code', required: true },
      { key: 'inputJson', label: 'Input JSON' },
      { key: 'outputJson', label: 'Output JSON' },
      { key: 'status', label: 'Preview status', type: 'select', options: ['COMPLETED', 'FAILED'], defaultValue: 'COMPLETED' },
    ],
    transitions: {},
  },
  {
    key: 'publishHistory',
    endpoint: '/designer/publish-history',
    sectionTitle: 'Publish history',
    singular: 'Publish record',
    createLabel: 'Record publish',
    writePerm: 'designer:publish:artifact',
    columns: [
      { key: 'artifactType', label: 'Artifact type' },
      { key: 'artifactCode', label: 'Artifact code' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
      { key: 'publishedAt', label: 'Published at' },
    ],
    fields: [
      { key: 'artifactType', label: 'Artifact type', defaultValue: 'FORM', required: true },
      { key: 'artifactCode', label: 'Artifact code', required: true },
      { key: 'version', label: 'Published version', type: 'number', defaultValue: '1', required: true, valueType: 'number' },
    ],
    transitions: {},
  },
  {
    key: 'rollbacks',
    endpoint: '/designer/rollbacks',
    sectionTitle: 'Rollback history',
    singular: 'Rollback',
    createLabel: 'Record rollback',
    writePerm: 'designer:publish:artifact',
    columns: [
      { key: 'artifactType', label: 'Artifact type' },
      { key: 'artifactCode', label: 'Artifact code' },
      { key: 'fromVersion', label: 'From version' },
      { key: 'toVersion', label: 'To version' },
      { key: 'status', label: 'Status' },
      { key: 'rolledBackAt', label: 'Rolled back at' },
    ],
    fields: [
      { key: 'artifactType', label: 'Artifact type', defaultValue: 'FORM', required: true },
      { key: 'artifactCode', label: 'Artifact code', required: true },
      { key: 'fromVersion', label: 'From version', type: 'number', defaultValue: '1', required: true, valueType: 'number' },
      { key: 'toVersion', label: 'To version', type: 'number', defaultValue: '1', required: true, valueType: 'number' },
    ],
    transitions: {},
  },
];

const TABS = [
  { key: 'forms', label: 'Forms', resources: [RESOURCES[0]] },
  { key: 'fields', label: 'Fields', resources: [RESOURCES[1]] },
  { key: 'rules', label: 'Rules', resources: [RESOURCES[2]] },
  { key: 'prints', label: 'Prints', resources: [RESOURCES[3]] },
  { key: 'workflows', label: 'Workflows', resources: [RESOURCES[4]] },
  { key: 'versions', label: 'Versions', resources: [RESOURCES[5]] },
  { key: 'previews', label: 'Previews', resources: [RESOURCES[6]] },
  { key: 'publish-history', label: 'Publish history', resources: [RESOURCES[7]] },
  { key: 'rollbacks', label: 'Rollbacks', resources: [RESOURCES[8]] },
];

const SUMMARY_CARDS: { key: string; label: string }[] = [
  { key: 'forms', label: 'Forms' },
  { key: 'activeForms', label: 'Active forms' },
  { key: 'fields', label: 'Fields' },
  { key: 'rules', label: 'Rules' },
  { key: 'prints', label: 'Prints' },
  { key: 'workflows', label: 'Workflows' },
  { key: 'publishedVersions', label: 'Published versions' },
  { key: 'previews', label: 'Previews' },
  { key: 'publishHistory', label: 'Publish history' },
  { key: 'rollbacks', label: 'Rollbacks' },
];

function initialResourceForm(def: ResourceDef): Record<string, string> {
  return def.fields.reduce<Record<string, string>>((acc, field) => {
    acc[field.key] = field.defaultValue ?? '';
    return acc;
  }, {});
}

function initialForms(): Record<string, Record<string, string>> {
  return RESOURCES.reduce<Record<string, Record<string, string>>>((acc, def) => {
    acc[def.key] = initialResourceForm(def);
    return acc;
  }, {});
}

function buildPayload(def: ResourceDef, form: Record<string, string>): Record<string, unknown> {
  const payload: Record<string, unknown> = {};
  for (const field of def.fields) {
    const value = (form[field.key] ?? '').trim();
    if (value === '') {
      payload[field.key] = null;
    } else if (field.valueType === 'boolean') {
      payload[field.key] = value === 'true';
    } else if (field.valueType === 'number' || field.type === 'number') {
      payload[field.key] = Number(value);
    } else {
      payload[field.key] = value;
    }
  }
  return payload;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'COMPLETED'].includes(upper)) return 'success';
  if (['FAILED', 'ROLLED_BACK'].includes(upper)) return 'critical';
  if (['DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

export function DesignerWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('forms');
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(() => initialForms());
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const results = await Promise.all([
        ...RESOURCES.map((def) => apiFetch<Row[]>(def.endpoint).catch(() => [] as Row[])),
        apiFetch<Summary>('/designer/summary').catch(() => null),
      ]);
      const next: Record<string, Row[]> = {};
      RESOURCES.forEach((def, index) => {
        const value = results[index];
        next[def.key] = Array.isArray(value) ? (value as Row[]) : [];
      });
      setRows(next);
      setSummary(results[RESOURCES.length] as Summary | null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load designer studio');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['designer'], load);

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

  async function createResource(def: ResourceDef) {
    const ok = await act(def.endpoint, `create-${def.key}`, buildPayload(def, forms[def.key] ?? {}));
    if (ok) {
      setForms((prev) => ({ ...prev, [def.key]: initialResourceForm(def) }));
      setNotice(`${def.singular} created.`);
    }
  }

  async function applyTransition(def: ResourceDef, row: Row, transition: Transition) {
    const rowId = String(row.id ?? '');
    const ok = await act(
      `${def.endpoint}/${rowId}/status`,
      `${def.key}-${rowId}`,
      { status: transition.status },
      'PATCH',
    );
    if (ok) setNotice(`${def.singular} marked ${transition.status}.`);
  }

  const cards = summary
    ? SUMMARY_CARDS.map((card) => ({ label: card.label, value: String(summary[card.key] ?? 0) }))
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('No-Code Designer Studio')}
        description="Design forms, fields, rules, print layouts and workflows with versioning, previews, publish history and rollback."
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
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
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
            {TABS.map((entry) => (
              <TabsTrigger key={entry.key} value={entry.key}>
                {entry.label}
              </TabsTrigger>
            ))}
          </TabsList>

          {TABS.map((entry) => (
            <TabsContent key={entry.key} value={entry.key}>
              <Stack gap={16}>
                {entry.resources.map((def) => {
                  const resourceRows = rows[def.key] ?? [];
                  const form = forms[def.key] ?? initialResourceForm(def);
                  const missingRequired = def.fields.some(
                    (field) => field.required && !(form[field.key] ?? '').trim(),
                  );
                  return (
                    <Stack key={def.key} gap={16}>
                      <ContentPanel>
                        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{def.sectionTitle}</h2>
                        <Table>
                          <TableHeader>
                            <TableRow>
                              {def.columns.map((column) => (
                                <TableHead key={column.key}>{column.label}</TableHead>
                              ))}
                              <TableHead />
                            </TableRow>
                          </TableHeader>
                          <TableBody>
                            {resourceRows.length === 0 ? (
                              <TableRow>
                                <TableCell colSpan={def.columns.length + 1}>No records yet.</TableCell>
                              </TableRow>
                            ) : null}
                            {resourceRows.map((row) => {
                              const rowId = String(row.id ?? '');
                              const currentStatus = String(row.status ?? '');
                              const transitions = def.transitions[currentStatus] ?? [];
                              return (
                                <TableRow key={rowId}>
                                  {def.columns.map((column) => {
                                    const raw = row[column.key];
                                    const display = raw === null || raw === undefined || raw === '' ? '-' : String(raw);
                                    return (
                                      <TableCell key={column.key}>
                                        {column.key === 'status' ? (
                                          <Badge variant={statusTone(currentStatus)}>{display}</Badge>
                                        ) : (
                                          display
                                        )}
                                      </TableCell>
                                    );
                                  })}
                                  <TableCell>
                                    <Can anyOf={def.actionPerm ?? def.writePerm}>
                                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                                        {transitions.map((transition) => (
                                          <Button
                                            key={transition.status}
                                            size="sm"
                                            disabled={busy === `${def.key}-${rowId}`}
                                            onClick={() => void applyTransition(def, row, transition)}
                                          >
                                            {transition.label}
                                          </Button>
                                        ))}
                                      </div>
                                    </Can>
                                  </TableCell>
                                </TableRow>
                              );
                            })}
                          </TableBody>
                        </Table>
                      </ContentPanel>

                      <Can anyOf={def.writePerm}>
                        <ContentPanel>
                          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New {def.singular.toLowerCase()}</h2>
                          <div style={{ display: 'grid', gap: 10 }}>
                            <div
                              style={{
                                display: 'grid',
                                gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
                                gap: 10,
                              }}
                            >
                              {def.fields.map((field) =>
                                field.type === 'select' ? (
                                  <Select
                                    key={field.key}
                                    label={field.label}
                                    value={form[field.key] ?? ''}
                                    onChange={(e) =>
                                      setForms((prev) => ({
                                        ...prev,
                                        [def.key]: { ...(prev[def.key] ?? {}), [field.key]: e.target.value },
                                      }))
                                    }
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
                                    type={field.type === 'number' ? 'number' : undefined}
                                    value={form[field.key] ?? ''}
                                    onChange={(e) =>
                                      setForms((prev) => ({
                                        ...prev,
                                        [def.key]: { ...(prev[def.key] ?? {}), [field.key]: e.target.value },
                                      }))
                                    }
                                  />
                                ),
                              )}
                            </div>
                            <div>
                              <Button
                                disabled={busy === `create-${def.key}` || missingRequired}
                                onClick={() => void createResource(def)}
                              >
                                {def.createLabel}
                              </Button>
                            </div>
                          </div>
                        </ContentPanel>
                      </Can>
                    </Stack>
                  );
                })}
              </Stack>
            </TabsContent>
          ))}
        </Tabs>
      </Stack>
    </div>
  );
}
