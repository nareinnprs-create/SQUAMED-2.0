'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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
  type?: 'text' | 'number' | 'date';
  required?: boolean;
  defaultValue?: string;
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
  columns: ColumnDef[];
  fields: FieldDef[];
  transitions: Record<string, Transition[]>;
}

interface TabDef {
  key: string;
  label: string;
  resources: ResourceDef[];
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
    endpoint: '/config-plus/forms',
    sectionTitle: 'Form definitions',
    singular: 'Form',
    createLabel: 'Create form',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'formCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'formCode', label: 'Form code', required: true },
      { key: 'name', label: 'Form name', required: true },
      { key: 'schemaJson', label: 'Schema JSON' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'rules',
    endpoint: '/config-plus/rules',
    sectionTitle: 'Rule definitions',
    singular: 'Rule',
    createLabel: 'Create rule',
    writePerm: 'configplus:write:studio',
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
    key: 'printTemplates',
    endpoint: '/config-plus/print-templates',
    sectionTitle: 'Print templates',
    singular: 'Print template',
    createLabel: 'Create print template',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'templateCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'format', label: 'Format' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'templateCode', label: 'Template code', required: true },
      { key: 'name', label: 'Template name', required: true },
      { key: 'format', label: 'Template format', defaultValue: 'HTML' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'workflows',
    endpoint: '/config-plus/workflows',
    sectionTitle: 'Workflow definitions',
    singular: 'Workflow',
    createLabel: 'Create workflow',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'workflowCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'states', label: 'States' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'workflowCode', label: 'Workflow code', required: true },
      { key: 'name', label: 'Workflow name', required: true },
      { key: 'states', label: 'Workflow states' },
    ],
    transitions: DEFINITION_TRANSITIONS,
  },
  {
    key: 'configVersions',
    endpoint: '/config-plus/config-versions',
    sectionTitle: 'Config versions',
    singular: 'Config version',
    createLabel: 'Create config version',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'configType', label: 'Type' },
      { key: 'configCode', label: 'Code' },
      { key: 'version', label: 'Version' },
      { key: 'status', label: 'Status' },
      { key: 'publishedAt', label: 'Published at' },
    ],
    fields: [
      { key: 'configType', label: 'Config type', required: true, defaultValue: 'FORM' },
      { key: 'configCode', label: 'Config code', required: true },
      { key: 'version', label: 'Config version', type: 'number', defaultValue: '1' },
    ],
    transitions: {
      DRAFT: [{ label: 'Publish', status: 'PUBLISHED' }],
      PUBLISHED: [{ label: 'Roll back', status: 'ROLLED_BACK' }],
    },
  },
  {
    key: 'sopMappings',
    endpoint: '/config-plus/sop-mappings',
    sectionTitle: 'SOP mapping',
    singular: 'SOP mapping',
    createLabel: 'Create SOP mapping',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'sopCode', label: 'SOP code' },
      { key: 'processName', label: 'Process' },
      { key: 'moduleCode', label: 'Module' },
      { key: 'owner', label: 'Owner' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'sopCode', label: 'SOP code', required: true },
      { key: 'processName', label: 'Process name', required: true },
      { key: 'moduleCode', label: 'Module code' },
      { key: 'owner', label: 'SOP owner' },
    ],
    transitions: {
      DRAFT: [{ label: 'Map', status: 'MAPPED' }],
      MAPPED: [{ label: 'Approve', status: 'APPROVED' }],
    },
  },
  {
    key: 'trainingCourses',
    endpoint: '/config-plus/training-courses',
    sectionTitle: 'Training courses',
    singular: 'Course',
    createLabel: 'Create course',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'courseCode', label: 'Code' },
      { key: 'title', label: 'Title' },
      { key: 'roleCode', label: 'Role' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'courseCode', label: 'Course code', required: true },
      { key: 'title', label: 'Course title', required: true },
      { key: 'roleCode', label: 'Role code' },
    ],
    transitions: {
      DRAFT: [{ label: 'Activate', status: 'ACTIVE' }],
      ACTIVE: [{ label: 'Retire', status: 'RETIRED' }],
    },
  },
  {
    key: 'trainingAssignments',
    endpoint: '/config-plus/training-assignments',
    sectionTitle: 'Training assignments',
    singular: 'Training assignment',
    createLabel: 'Assign training',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'staffName', label: 'Staff' },
      { key: 'courseId', label: 'Course ID' },
      { key: 'scorePct', label: 'Score %' },
      { key: 'status', label: 'Status' },
      { key: 'completedAt', label: 'Completed at' },
    ],
    fields: [
      { key: 'staffName', label: 'Assigned staff name', required: true },
      { key: 'courseId', label: 'Assigned course ID' },
      { key: 'scorePct', label: 'Assignment score', type: 'number' },
    ],
    transitions: {
      ASSIGNED: [{ label: 'Start', status: 'IN_PROGRESS' }],
      IN_PROGRESS: [
        { label: 'Complete', status: 'COMPLETED' },
        { label: 'Fail', status: 'FAILED' },
      ],
    },
  },
  {
    key: 'superUsers',
    endpoint: '/config-plus/super-users',
    sectionTitle: 'Super user certifications',
    singular: 'Super user',
    createLabel: 'Add super user',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'staffName', label: 'Staff' },
      { key: 'roleCode', label: 'Role' },
      { key: 'status', label: 'Status' },
      { key: 'certifiedAt', label: 'Certified at' },
    ],
    fields: [
      { key: 'staffName', label: 'Super user name', required: true },
      { key: 'roleCode', label: 'Super user role', required: true },
    ],
    transitions: {
      PENDING: [{ label: 'Certify', status: 'CERTIFIED' }],
      CERTIFIED: [{ label: 'Expire', status: 'EXPIRED' }],
    },
  },
  {
    key: 'cutoverPlans',
    endpoint: '/config-plus/cutover-plans',
    sectionTitle: 'Cutover plans',
    singular: 'Cutover plan',
    createLabel: 'Create cutover plan',
    writePerm: 'configplus:manage:golive',
    columns: [
      { key: 'planName', label: 'Plan' },
      { key: 'goLiveDate', label: 'Go-live date' },
      { key: 'status', label: 'Status' },
      { key: 'approvedAt', label: 'Approved at' },
    ],
    fields: [
      { key: 'planName', label: 'Cutover plan name', required: true },
      { key: 'goLiveDate', label: 'Cutover go-live date', type: 'date' },
    ],
    transitions: {
      DRAFT: [{ label: 'Approve', status: 'APPROVED' }],
      APPROVED: [{ label: 'Start cutover', status: 'IN_PROGRESS' }],
      IN_PROGRESS: [{ label: 'Complete cutover', status: 'COMPLETED' }],
    },
  },
  {
    key: 'cutoverTasks',
    endpoint: '/config-plus/cutover-tasks',
    sectionTitle: 'Cutover tasks',
    singular: 'Cutover task',
    createLabel: 'Create cutover task',
    writePerm: 'configplus:manage:golive',
    columns: [
      { key: 'taskName', label: 'Task' },
      { key: 'owner', label: 'Owner' },
      { key: 'dueDate', label: 'Due date' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'taskName', label: 'Cutover task name', required: true },
      { key: 'cutoverPlanId', label: 'Cutover plan ID' },
      { key: 'owner', label: 'Cutover task owner' },
      { key: 'dueDate', label: 'Cutover task due date', type: 'date' },
    ],
    transitions: {
      OPEN: [{ label: 'Start task', status: 'IN_PROGRESS' }],
      IN_PROGRESS: [
        { label: 'Done', status: 'DONE' },
        { label: 'Block', status: 'BLOCKED' },
      ],
      BLOCKED: [{ label: 'Unblock', status: 'IN_PROGRESS' }],
    },
  },
  {
    key: 'hypercare',
    endpoint: '/config-plus/hypercare',
    sectionTitle: 'Hypercare tickets',
    singular: 'Hypercare ticket',
    createLabel: 'Raise hypercare ticket',
    writePerm: 'configplus:manage:golive',
    columns: [
      { key: 'title', label: 'Title' },
      { key: 'severity', label: 'Severity' },
      { key: 'status', label: 'Status' },
      { key: 'raisedAt', label: 'Raised at' },
      { key: 'resolvedAt', label: 'Resolved at' },
    ],
    fields: [
      { key: 'title', label: 'Hypercare title', required: true },
      { key: 'severity', label: 'Hypercare severity', defaultValue: 'MEDIUM' },
    ],
    transitions: {
      OPEN: [{ label: 'Resolve', status: 'RESOLVED' }],
    },
  },
  {
    key: 'releaseNotes',
    endpoint: '/config-plus/release-notes',
    sectionTitle: 'Release notes',
    singular: 'Release note',
    createLabel: 'Create release note',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'version', label: 'Version' },
      { key: 'title', label: 'Title' },
      { key: 'status', label: 'Status' },
      { key: 'publishedAt', label: 'Published at' },
    ],
    fields: [
      { key: 'version', label: 'Release version', required: true },
      { key: 'title', label: 'Release title', required: true },
      { key: 'body', label: 'Release body' },
    ],
    transitions: {
      DRAFT: [{ label: 'Publish release', status: 'PUBLISHED' }],
    },
  },
  {
    key: 'helpArticles',
    endpoint: '/config-plus/help-articles',
    sectionTitle: 'Help articles',
    singular: 'Help article',
    createLabel: 'Create help article',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'slug', label: 'Slug' },
      { key: 'title', label: 'Title' },
      { key: 'languageCode', label: 'Language' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'slug', label: 'Article slug', required: true },
      { key: 'title', label: 'Article title', required: true },
      { key: 'languageCode', label: 'Article language', defaultValue: 'en' },
    ],
    transitions: {
      DRAFT: [{ label: 'Publish article', status: 'PUBLISHED' }],
      PUBLISHED: [{ label: 'Unpublish article', status: 'DRAFT' }],
    },
  },
  {
    key: 'slaTickets',
    endpoint: '/config-plus/sla-tickets',
    sectionTitle: 'SLA tickets',
    singular: 'SLA ticket',
    createLabel: 'Create SLA ticket',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'ticketNo', label: 'Ticket' },
      { key: 'subject', label: 'Subject' },
      { key: 'priority', label: 'Priority' },
      { key: 'slaHours', label: 'SLA hours' },
      { key: 'status', label: 'Status' },
      { key: 'dueAt', label: 'Due at' },
    ],
    fields: [
      { key: 'ticketNo', label: 'SLA ticket number', required: true },
      { key: 'subject', label: 'SLA subject', required: true },
      { key: 'priority', label: 'SLA priority', defaultValue: 'MEDIUM' },
      { key: 'slaHours', label: 'SLA target hours', type: 'number' },
    ],
    transitions: {
      OPEN: [
        { label: 'Start work', status: 'IN_PROGRESS' },
        { label: 'Mark breached', status: 'BREACHED' },
      ],
      IN_PROGRESS: [
        { label: 'Resolve ticket', status: 'RESOLVED' },
        { label: 'Mark breached', status: 'BREACHED' },
      ],
      BREACHED: [{ label: 'Resolve ticket', status: 'RESOLVED' }],
    },
  },
  {
    key: 'extensions',
    endpoint: '/config-plus/extensions',
    sectionTitle: 'Marketplace extensions',
    singular: 'Extension',
    createLabel: 'Add extension',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'extensionCode', label: 'Code' },
      { key: 'name', label: 'Name' },
      { key: 'category', label: 'Category' },
      { key: 'status', label: 'Status' },
      { key: 'installedAt', label: 'Installed at' },
    ],
    fields: [
      { key: 'extensionCode', label: 'Extension code', required: true },
      { key: 'name', label: 'Extension name', required: true },
      { key: 'category', label: 'Extension category' },
    ],
    transitions: {
      DRAFT: [{ label: 'Publish extension', status: 'PUBLISHED' }],
      PUBLISHED: [{ label: 'Install extension', status: 'INSTALLED' }],
    },
  },
  {
    key: 'roiMetrics',
    endpoint: '/config-plus/roi-metrics',
    sectionTitle: 'ROI metrics',
    singular: 'ROI metric',
    createLabel: 'Add ROI metric',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'metricCode', label: 'Metric' },
      { key: 'baselineValue', label: 'Baseline' },
      { key: 'currentValue', label: 'Current' },
      { key: 'period', label: 'Period' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'metricCode', label: 'ROI metric code', required: true },
      { key: 'baselineValue', label: 'ROI baseline value', type: 'number' },
      { key: 'currentValue', label: 'ROI current value', type: 'number' },
      { key: 'period', label: 'ROI period', required: true },
    ],
    transitions: {},
  },
  {
    key: 'pilotCriteria',
    endpoint: '/config-plus/pilot-criteria',
    sectionTitle: 'Pilot success criteria',
    singular: 'Pilot criterion',
    createLabel: 'Add pilot criterion',
    writePerm: 'configplus:write:studio',
    columns: [
      { key: 'criterion', label: 'Criterion' },
      { key: 'targetValue', label: 'Target' },
      { key: 'actualValue', label: 'Actual' },
      { key: 'status', label: 'Status' },
    ],
    fields: [
      { key: 'criterion', label: 'Pilot criterion', required: true },
      { key: 'targetValue', label: 'Pilot target value' },
      { key: 'actualValue', label: 'Pilot actual value' },
    ],
    transitions: {
      PENDING: [
        { label: 'Mark met', status: 'MET' },
        { label: 'Mark not met', status: 'NOT_MET' },
      ],
    },
  },
];

const TABS: TabDef[] = [
  { key: 'forms', label: 'Forms', resources: [RESOURCES[0]] },
  { key: 'rules', label: 'Rules', resources: [RESOURCES[1]] },
  { key: 'print-templates', label: 'Print templates', resources: [RESOURCES[2]] },
  { key: 'workflows', label: 'Workflows', resources: [RESOURCES[3]] },
  { key: 'config-versions', label: 'Config versions', resources: [RESOURCES[4]] },
  { key: 'sop-mappings', label: 'SOP mapping', resources: [RESOURCES[5]] },
  { key: 'training', label: 'Training', resources: [RESOURCES[6], RESOURCES[7]] },
  { key: 'super-users', label: 'Super users', resources: [RESOURCES[8]] },
  { key: 'cutover', label: 'Cutover', resources: [RESOURCES[9], RESOURCES[10]] },
  { key: 'hypercare', label: 'Hypercare', resources: [RESOURCES[11]] },
  { key: 'release-notes', label: 'Release notes', resources: [RESOURCES[12]] },
  { key: 'help', label: 'Help', resources: [RESOURCES[13]] },
  { key: 'sla', label: 'SLA', resources: [RESOURCES[14]] },
  { key: 'extensions', label: 'Extensions', resources: [RESOURCES[15]] },
  { key: 'roi', label: 'ROI', resources: [RESOURCES[16]] },
  { key: 'pilot', label: 'Pilot criteria', resources: [RESOURCES[17]] },
];

const SUMMARY_CARDS: { key: string; label: string }[] = [
  { key: 'activeForms', label: 'Active forms' },
  { key: 'activeRules', label: 'Active rules' },
  { key: 'activePrintTemplates', label: 'Active print templates' },
  { key: 'activeWorkflows', label: 'Active workflows' },
  { key: 'publishedConfigVersions', label: 'Published config versions' },
  { key: 'approvedSops', label: 'Approved SOPs' },
  { key: 'activeCourses', label: 'Active courses' },
  { key: 'completedAssignments', label: 'Completed assignments' },
  { key: 'certifiedSuperUsers', label: 'Certified super users' },
  { key: 'approvedCutoverPlans', label: 'Approved cutover plans' },
  { key: 'openCutoverTasks', label: 'Open cutover tasks' },
  { key: 'openHypercare', label: 'Open hypercare tickets' },
  { key: 'publishedReleaseNotes', label: 'Published release notes' },
  { key: 'publishedHelpArticles', label: 'Published help articles' },
  { key: 'openSlaTickets', label: 'Open SLA tickets' },
  { key: 'installedExtensions', label: 'Installed extensions' },
  { key: 'roiMetrics', label: 'ROI metrics' },
  { key: 'metPilotCriteria', label: 'Met pilot criteria' },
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
    } else if (field.type === 'number') {
      payload[field.key] = Number(value);
    } else {
      payload[field.key] = value;
    }
  }
  return payload;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (
    [
      'ACTIVE',
      'PUBLISHED',
      'APPROVED',
      'MAPPED',
      'COMPLETED',
      'CERTIFIED',
      'DONE',
      'RESOLVED',
      'INSTALLED',
      'MET',
    ].includes(upper)
  ) {
    return 'success';
  }
  if (['RETIRED', 'ROLLED_BACK', 'FAILED', 'EXPIRED', 'BLOCKED', 'BREACHED', 'NOT_MET'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING', 'OPEN', 'ASSIGNED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function ConfigPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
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
        apiFetch<Summary>('/config-plus/summary').catch(() => null),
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
      setError(e instanceof Error ? e.message : 'Failed to load configuration studio');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['configplus'], load);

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
        title={t('Configuration, Implementation & Adoption')}
        description="Configuration definitions, SOP mapping, training, super users, cutover, hypercare, release notes, help, SLA, extensions, ROI and pilot adoption."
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
                                    <Can anyOf={def.writePerm}>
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
                              {def.fields.map((field) => (
                                <Input
                                  key={field.key}
                                  label={field.label}
                                  type={field.type === 'number' ? 'number' : field.type === 'date' ? 'date' : undefined}
                                  value={form[field.key] ?? ''}
                                  onChange={(e) =>
                                    setForms((prev) => ({
                                      ...prev,
                                      [def.key]: { ...(prev[def.key] ?? {}), [field.key]: e.target.value },
                                    }))
                                  }
                                />
                              ))}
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
