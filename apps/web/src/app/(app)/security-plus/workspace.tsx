'use client';

import { useCallback, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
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

type Row = Record<string, unknown> & { id: string; status?: string };

interface Summary {
  activeZeroTrust: number;
  openSiemEvents: number;
  openSocIncidents: number;
  activeWafRules: number;
  pamRotationDue: number;
  completedBackups: number;
  completedRestoreDrills: number;
  openIncidents: number;
  pendingBreaches: number;
  vulnerableSbom: number;
}

type FieldDef =
  | { name: string; label: string; kind: 'text' | 'number' | 'date' }
  | { name: string; label: string; kind: 'select'; options: string[] };

interface Transition {
  label: string;
  status: string;
}

interface TabDef {
  key: string;
  label: string;
  endpoint: string;
  permission: string;
  columns: { label: string; render: (row: Row) => ReactNode }[];
  empty: string;
  formTitle: string;
  createLabel: string;
  createNotice: string;
  fields: FieldDef[];
  required: string[];
  initialForm: Record<string, string>;
  buildBody: (form: Record<string, string>) => Record<string, unknown>;
  transitions: (row: Row) => Transition[];
}

const WRITE = 'securityplus:write:assurance';
const INCIDENT = 'securityplus:manage:incident';

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'PASSED', 'RESOLVED', 'CLOSED', 'CLEAN', 'PATCHED', 'ROTATED', 'NOTIFIED'].includes(upper)) {
    return 'success';
  }
  if (['FAILED', 'REVOKED', 'VULNERABLE'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING', 'PLANNED', 'ROTATION_DUE', 'PAUSED', 'INACTIVE'].includes(upper)) return 'warning';
  if (['TRIAGED', 'INVESTIGATING', 'CONTAINED', 'IN_PROGRESS', 'RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

function statusColumn(label = 'Status') {
  return {
    label,
    render: (row: Row) => {
      const value = String(row.status ?? '');
      return <Badge variant={statusTone(value)}>{value}</Badge>;
    },
  };
}

function textColumn(key: string, label: string) {
  return {
    label,
    render: (row: Row) => {
      const value = row[key];
      return value === null || value === undefined || value === '' ? '-' : String(value);
    },
  };
}

function shortIdColumn(key: string, label: string) {
  return {
    label,
    render: (row: Row) => {
      const value = row[key];
      return value ? String(value).slice(0, 8) : '-';
    },
  };
}

const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

const TABS: TabDef[] = [
  {
    key: 'zero-trust',
    label: 'Zero trust',
    endpoint: 'zero-trust',
    permission: WRITE,
    columns: [textColumn('policyName', 'Policy'), textColumn('scope', 'Scope'), statusColumn()],
    empty: 'No zero trust policies recorded.',
    formTitle: 'New zero trust policy',
    createLabel: 'Create policy',
    createNotice: 'Zero trust policy saved.',
    fields: [
      { name: 'policyName', label: 'Policy name', kind: 'text' },
      { name: 'scope', label: 'Scope', kind: 'text' },
    ],
    required: ['policyName', 'scope'],
    initialForm: { policyName: '', scope: '' },
    buildBody: (f) => ({ policyName: f.policyName, scope: f.scope }),
    transitions: (row) =>
      row.status === 'ACTIVE'
        ? [{ label: 'Pause', status: 'INACTIVE' }]
        : [{ label: 'Activate', status: 'ACTIVE' }],
  },
  {
    key: 'siem',
    label: 'SIEM',
    endpoint: 'siem-events',
    permission: WRITE,
    columns: [
      textColumn('source', 'Source'),
      textColumn('severity', 'Severity'),
      textColumn('eventType', 'Event type'),
      textColumn('occurredAt', 'Occurred at'),
      statusColumn(),
    ],
    empty: 'No SIEM events recorded.',
    formTitle: 'Record SIEM event',
    createLabel: 'Create SIEM event',
    createNotice: 'SIEM event recorded.',
    fields: [
      { name: 'source', label: 'Source', kind: 'text' },
      { name: 'severity', label: 'Severity', kind: 'select', options: SEVERITIES },
      { name: 'eventType', label: 'Event type', kind: 'text' },
    ],
    required: ['source', 'severity', 'eventType'],
    initialForm: { source: '', severity: 'MEDIUM', eventType: '' },
    buildBody: (f) => ({ source: f.source, severity: f.severity, eventType: f.eventType }),
    transitions: (row) =>
      row.status === 'OPEN'
        ? [{ label: 'Triage', status: 'TRIAGED' }]
        : row.status === 'TRIAGED'
          ? [{ label: 'Close', status: 'CLOSED' }]
          : [],
  },
  {
    key: 'soc',
    label: 'SOC incidents',
    endpoint: 'soc-incidents',
    permission: INCIDENT,
    columns: [
      textColumn('title', 'Title'),
      textColumn('severity', 'Severity'),
      shortIdColumn('assignedTo', 'Assigned to'),
      textColumn('openedAt', 'Opened at'),
      statusColumn(),
    ],
    empty: 'No SOC incidents recorded.',
    formTitle: 'Open SOC incident',
    createLabel: 'Create SOC incident',
    createNotice: 'SOC incident opened.',
    fields: [
      { name: 'title', label: 'Incident title', kind: 'text' },
      { name: 'severity', label: 'Severity', kind: 'select', options: SEVERITIES },
    ],
    required: ['title', 'severity'],
    initialForm: { title: '', severity: 'HIGH' },
    buildBody: (f) => ({ title: f.title, severity: f.severity }),
    transitions: (row) =>
      row.status === 'OPEN'
        ? [{ label: 'Investigate', status: 'INVESTIGATING' }]
        : row.status === 'INVESTIGATING'
          ? [{ label: 'Contain', status: 'CONTAINED' }]
          : row.status === 'CONTAINED'
            ? [{ label: 'Close', status: 'CLOSED' }]
            : [],
  },
  {
    key: 'waf',
    label: 'WAF',
    endpoint: 'waf-rules',
    permission: WRITE,
    columns: [
      textColumn('ruleName', 'Rule'),
      textColumn('pattern', 'Pattern'),
      textColumn('action', 'Action'),
      statusColumn(),
    ],
    empty: 'No WAF rules recorded.',
    formTitle: 'New WAF rule',
    createLabel: 'Create WAF rule',
    createNotice: 'WAF rule saved.',
    fields: [
      { name: 'ruleName', label: 'Rule name', kind: 'text' },
      { name: 'pattern', label: 'Pattern', kind: 'text' },
      { name: 'action', label: 'Action', kind: 'select', options: ['BLOCK', 'ALLOW', 'LOG'] },
    ],
    required: ['ruleName', 'action'],
    initialForm: { ruleName: '', pattern: '', action: 'BLOCK' },
    buildBody: (f) => ({ ruleName: f.ruleName, pattern: f.pattern || null, action: f.action }),
    transitions: (row) =>
      row.status === 'ACTIVE'
        ? [{ label: 'Pause', status: 'PAUSED' }]
        : [{ label: 'Activate', status: 'ACTIVE' }],
  },
  {
    key: 'pam',
    label: 'PAM',
    endpoint: 'pam-credentials',
    permission: WRITE,
    columns: [
      textColumn('credentialName', 'Credential'),
      textColumn('vaultRef', 'Vault ref'),
      textColumn('rotationDue', 'Rotation due'),
      statusColumn(),
    ],
    empty: 'No PAM credentials recorded.',
    formTitle: 'New PAM credential',
    createLabel: 'Create PAM credential',
    createNotice: 'PAM credential saved.',
    fields: [
      { name: 'credentialName', label: 'Credential name', kind: 'text' },
      { name: 'vaultRef', label: 'Vault ref', kind: 'text' },
      { name: 'rotationDue', label: 'Rotation due', kind: 'date' },
    ],
    required: ['credentialName'],
    initialForm: { credentialName: '', vaultRef: '', rotationDue: '' },
    buildBody: (f) => ({
      credentialName: f.credentialName,
      vaultRef: f.vaultRef || null,
      rotationDue: f.rotationDue || null,
    }),
    transitions: (row) =>
      row.status === 'ACTIVE'
        ? [
            { label: 'Flag rotation due', status: 'ROTATION_DUE' },
            { label: 'Revoke', status: 'REVOKED' },
          ]
        : row.status === 'ROTATION_DUE'
          ? [
              { label: 'Mark rotated', status: 'ACTIVE' },
              { label: 'Revoke', status: 'REVOKED' },
            ]
          : [],
  },
  {
    key: 'backups',
    label: 'Backups',
    endpoint: 'backups',
    permission: WRITE,
    columns: [
      textColumn('backupRef', 'Backup ref'),
      textColumn('backupType', 'Type'),
      textColumn('immutabilityUntil', 'Immutable until'),
      textColumn('completedAt', 'Completed at'),
      statusColumn(),
    ],
    empty: 'No immutable backups recorded.',
    formTitle: 'Record immutable backup',
    createLabel: 'Create backup',
    createNotice: 'Backup recorded.',
    fields: [
      { name: 'backupRef', label: 'Backup ref', kind: 'text' },
      { name: 'backupType', label: 'Backup type', kind: 'select', options: ['FULL', 'INCREMENTAL'] },
      { name: 'immutabilityUntil', label: 'Immutable until', kind: 'date' },
    ],
    required: ['backupRef', 'backupType'],
    initialForm: { backupRef: '', backupType: 'FULL', immutabilityUntil: '' },
    buildBody: (f) => ({
      backupRef: f.backupRef,
      backupType: f.backupType,
      immutabilityUntil: f.immutabilityUntil ? new Date(`${f.immutabilityUntil}T00:00:00Z`).toISOString() : null,
    }),
    transitions: (row) =>
      row.status === 'COMPLETED'
        ? [{ label: 'Mark failed', status: 'FAILED' }]
        : [{ label: 'Mark completed', status: 'COMPLETED' }],
  },
  {
    key: 'restore',
    label: 'Restore drills',
    endpoint: 'restore-drills',
    permission: WRITE,
    columns: [
      shortIdColumn('backupId', 'Backup'),
      textColumn('rpoMinutes', 'RPO (min)'),
      textColumn('rtoMinutes', 'RTO (min)'),
      textColumn('evidenceRef', 'Evidence'),
      textColumn('executedAt', 'Executed at'),
      statusColumn(),
    ],
    empty: 'No restore drills recorded.',
    formTitle: 'Plan restore drill',
    createLabel: 'Create restore drill',
    createNotice: 'Restore drill saved.',
    fields: [
      { name: 'backupId', label: 'Backup ID', kind: 'text' },
      { name: 'rpoMinutes', label: 'RPO minutes', kind: 'number' },
      { name: 'rtoMinutes', label: 'RTO minutes', kind: 'number' },
      { name: 'evidenceRef', label: 'Evidence ref', kind: 'text' },
    ],
    required: [],
    initialForm: { backupId: '', rpoMinutes: '', rtoMinutes: '', evidenceRef: '' },
    buildBody: (f) => ({
      backupId: f.backupId || null,
      rpoMinutes: f.rpoMinutes ? Number(f.rpoMinutes) : null,
      rtoMinutes: f.rtoMinutes ? Number(f.rtoMinutes) : null,
      evidenceRef: f.evidenceRef || null,
    }),
    transitions: (row) =>
      row.status === 'PLANNED'
        ? [
            { label: 'Mark completed', status: 'COMPLETED' },
            { label: 'Mark failed', status: 'FAILED' },
          ]
        : [],
  },
  {
    key: 'load',
    label: 'Load tests',
    endpoint: 'load-tests',
    permission: WRITE,
    columns: [
      textColumn('scenario', 'Scenario'),
      textColumn('virtualUsers', 'Virtual users'),
      textColumn('p95Ms', 'P95 (ms)'),
      textColumn('errorPct', 'Error %'),
      textColumn('executedAt', 'Executed at'),
      statusColumn(),
    ],
    empty: 'No load test runs recorded.',
    formTitle: 'Plan load test',
    createLabel: 'Create load test',
    createNotice: 'Load test saved.',
    fields: [
      { name: 'scenario', label: 'Scenario', kind: 'text' },
      { name: 'virtualUsers', label: 'Virtual users', kind: 'number' },
      { name: 'p95Ms', label: 'P95 ms', kind: 'number' },
      { name: 'errorPct', label: 'Error pct', kind: 'number' },
    ],
    required: ['scenario', 'virtualUsers'],
    initialForm: { scenario: '', virtualUsers: '', p95Ms: '', errorPct: '' },
    buildBody: (f) => ({
      scenario: f.scenario,
      virtualUsers: Number(f.virtualUsers),
      p95Ms: f.p95Ms ? Number(f.p95Ms) : null,
      errorPct: f.errorPct ? Number(f.errorPct) : null,
    }),
    transitions: (row) =>
      row.status === 'PLANNED'
        ? [{ label: 'Start run', status: 'RUNNING' }]
        : row.status === 'RUNNING'
          ? [
              { label: 'Mark passed', status: 'PASSED' },
              { label: 'Mark failed', status: 'FAILED' },
            ]
          : [],
  },
  {
    key: 'chaos',
    label: 'Chaos',
    endpoint: 'chaos',
    permission: WRITE,
    columns: [
      textColumn('experimentName', 'Experiment'),
      textColumn('targetComponent', 'Target'),
      textColumn('result', 'Result'),
      textColumn('executedAt', 'Executed at'),
      statusColumn(),
    ],
    empty: 'No chaos experiments recorded.',
    formTitle: 'Plan chaos experiment',
    createLabel: 'Create experiment',
    createNotice: 'Chaos experiment saved.',
    fields: [
      { name: 'experimentName', label: 'Experiment name', kind: 'text' },
      { name: 'targetComponent', label: 'Target component', kind: 'text' },
    ],
    required: ['experimentName', 'targetComponent'],
    initialForm: { experimentName: '', targetComponent: '' },
    buildBody: (f) => ({ experimentName: f.experimentName, targetComponent: f.targetComponent }),
    transitions: (row) =>
      row.status === 'PLANNED'
        ? [
            { label: 'Mark completed', status: 'COMPLETED' },
            { label: 'Mark failed', status: 'FAILED' },
          ]
        : [],
  },
  {
    key: 'incident',
    label: 'Incident response',
    endpoint: 'incident-response',
    permission: INCIDENT,
    columns: [
      textColumn('incidentType', 'Incident type'),
      textColumn('severity', 'Severity'),
      textColumn('notifiedAt', 'Notified at'),
      textColumn('closedAt', 'Closed at'),
      statusColumn(),
    ],
    empty: 'No incident response cases recorded.',
    formTitle: 'Open incident response case',
    createLabel: 'Create incident case',
    createNotice: 'Incident response case opened.',
    fields: [
      { name: 'incidentType', label: 'Incident type', kind: 'text' },
      { name: 'severity', label: 'Severity', kind: 'select', options: SEVERITIES },
    ],
    required: ['incidentType', 'severity'],
    initialForm: { incidentType: '', severity: 'HIGH' },
    buildBody: (f) => ({ incidentType: f.incidentType, severity: f.severity }),
    transitions: (row) =>
      row.status === 'OPEN'
        ? [{ label: 'Contain', status: 'CONTAINED' }]
        : row.status === 'CONTAINED'
          ? [{ label: 'Resolve', status: 'RESOLVED' }]
          : row.status === 'RESOLVED'
            ? [{ label: 'Close', status: 'CLOSED' }]
            : [],
  },
  {
    key: 'breach',
    label: 'Breach notices',
    endpoint: 'breach-notifications',
    permission: INCIDENT,
    columns: [
      shortIdColumn('caseId', 'Case'),
      textColumn('authority', 'Authority'),
      textColumn('notifiedAt', 'Notified at'),
      statusColumn(),
    ],
    empty: 'No breach notifications recorded.',
    formTitle: 'New breach notification',
    createLabel: 'Create breach notice',
    createNotice: 'Breach notification saved.',
    fields: [
      { name: 'caseId', label: 'Case ID', kind: 'text' },
      { name: 'authority', label: 'Authority', kind: 'text' },
    ],
    required: [],
    initialForm: { caseId: '', authority: '' },
    buildBody: (f) => ({ caseId: f.caseId || null, authority: f.authority || null }),
    transitions: (row) =>
      row.status === 'PENDING'
        ? [{ label: 'Notify', status: 'NOTIFIED' }]
        : row.status === 'NOTIFIED'
          ? [{ label: 'Close', status: 'CLOSED' }]
          : [],
  },
  {
    key: 'vapt',
    label: 'VAPT',
    endpoint: 'vapt',
    permission: WRITE,
    columns: [
      textColumn('vendorName', 'Vendor'),
      textColumn('scope', 'Scope'),
      textColumn('reportRef', 'Report ref'),
      textColumn('completedAt', 'Completed at'),
      statusColumn(),
    ],
    empty: 'No VAPT engagements recorded.',
    formTitle: 'New VAPT engagement',
    createLabel: 'Create VAPT engagement',
    createNotice: 'VAPT engagement saved.',
    fields: [
      { name: 'vendorName', label: 'Vendor name', kind: 'text' },
      { name: 'scope', label: 'Scope', kind: 'text' },
    ],
    required: ['vendorName'],
    initialForm: { vendorName: '', scope: '' },
    buildBody: (f) => ({ vendorName: f.vendorName, scope: f.scope || null }),
    transitions: (row) =>
      row.status === 'PLANNED'
        ? [{ label: 'Start engagement', status: 'IN_PROGRESS' }]
        : row.status === 'IN_PROGRESS'
          ? [{ label: 'Complete', status: 'COMPLETED' }]
          : [],
  },
  {
    key: 'sbom',
    label: 'SBOM',
    endpoint: 'sbom',
    permission: WRITE,
    columns: [
      textColumn('componentName', 'Component'),
      textColumn('version', 'Version'),
      textColumn('license', 'License'),
      statusColumn('Vulnerability'),
    ],
    empty: 'No SBOM components recorded.',
    formTitle: 'New SBOM component',
    createLabel: 'Create SBOM component',
    createNotice: 'SBOM component saved.',
    fields: [
      { name: 'componentName', label: 'Component name', kind: 'text' },
      { name: 'version', label: 'Version', kind: 'text' },
      { name: 'license', label: 'License', kind: 'text' },
    ],
    required: ['componentName', 'version'],
    initialForm: { componentName: '', version: '', license: '' },
    buildBody: (f) => ({
      componentName: f.componentName,
      version: f.version,
      license: f.license || null,
    }),
    transitions: () => [],
  },
  {
    key: 'key-custody',
    label: 'Key custody',
    endpoint: 'key-custody',
    permission: WRITE,
    columns: [
      textColumn('keyAlias', 'Key alias'),
      textColumn('custodian', 'Custodian'),
      textColumn('rotationDue', 'Rotation due'),
      statusColumn(),
    ],
    empty: 'No key custody records.',
    formTitle: 'New key custody record',
    createLabel: 'Create key record',
    createNotice: 'Key custody record saved.',
    fields: [
      { name: 'keyAlias', label: 'Key alias', kind: 'text' },
      { name: 'custodian', label: 'Custodian', kind: 'text' },
      { name: 'rotationDue', label: 'Rotation due', kind: 'date' },
    ],
    required: ['keyAlias'],
    initialForm: { keyAlias: '', custodian: '', rotationDue: '' },
    buildBody: (f) => ({
      keyAlias: f.keyAlias,
      custodian: f.custodian || null,
      rotationDue: f.rotationDue || null,
    }),
    transitions: (row) =>
      row.status === 'ACTIVE'
        ? [
            { label: 'Rotate', status: 'ROTATED' },
            { label: 'Revoke', status: 'REVOKED' },
          ]
        : [],
  },
];

const initialForms = Object.fromEntries(TABS.map((tab) => [tab.key, tab.initialForm]));

export function SecurityPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('zero-trust');
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(initialForms);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [summaryResult, ...lists] = await Promise.all([
        apiFetch<Summary>('/security-plus/summary').catch(() => null),
        ...TABS.map((tab) => apiFetch<Row[]>(`/security-plus/${tab.endpoint}`).catch(() => [] as Row[])),
      ]);
      setSummary(summaryResult);
      setRows(
        Object.fromEntries(TABS.map((tab, index) => [tab.key, Array.isArray(lists[index]) ? (lists[index] as Row[]) : []])),
      );
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load security, resilience and assurance workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['securityplus'], load);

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

  function updateForm(tabKey: string, name: string, value: string) {
    setForms((prev) => ({ ...prev, [tabKey]: { ...prev[tabKey], [name]: value } }));
  }

  async function createRow(def: TabDef) {
    const ok = await act(`/security-plus/${def.endpoint}`, def.key, def.buildBody(forms[def.key] ?? def.initialForm), 'POST');
    if (ok) {
      setForms((prev) => ({ ...prev, [def.key]: def.initialForm }));
      setNotice(def.createNotice);
    }
  }

  const cards = summary
    ? [
        { label: 'Active zero trust policies', value: String(summary.activeZeroTrust ?? 0) },
        { label: 'Open SIEM events', value: String(summary.openSiemEvents ?? 0) },
        { label: 'Open SOC incidents', value: String(summary.openSocIncidents ?? 0) },
        { label: 'Active WAF rules', value: String(summary.activeWafRules ?? 0) },
        { label: 'PAM rotation due', value: String(summary.pamRotationDue ?? 0) },
        { label: 'Completed backups', value: String(summary.completedBackups ?? 0) },
        { label: 'Completed restore drills', value: String(summary.completedRestoreDrills ?? 0) },
        { label: 'Open incidents', value: String(summary.openIncidents ?? 0) },
        { label: 'Pending breaches', value: String(summary.pendingBreaches ?? 0) },
        { label: 'Vulnerable SBOM components', value: String(summary.vulnerableSbom ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Security, Resilience & Assurance Plus')}
        description="Zero trust, SIEM, SOC, WAF, PAM, immutable backups, restore drills, load tests, chaos, incident response, breach notices, VAPT, SBOM and key custody."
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
            const list = rows[def.key] ?? [];
            const form = forms[def.key] ?? def.initialForm;
            const blocked = def.required.some((name) => !(form[name] ?? '').trim());
            return (
              <TabsContent key={def.key} value={def.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {def.columns.map((column) => (
                            <TableHead key={column.label}>{column.label}</TableHead>
                          ))}
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {list.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={def.columns.length + 1}>{def.empty}</TableCell>
                          </TableRow>
                        ) : null}
                        {list.map((row) => (
                          <TableRow key={row.id}>
                            {def.columns.map((column) => (
                              <TableCell key={column.label}>{column.render(row)}</TableCell>
                            ))}
                            <TableCell>
                              <Can anyOf={def.permission}>
                                <div style={{ display: 'flex', gap: 6 }}>
                                  {def.transitions(row).map((transition) => (
                                    <Button
                                      key={transition.status}
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `${def.key}-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/security-plus/${def.endpoint}/${row.id}/status`,
                                          `${def.key}-${row.id}`,
                                          { status: transition.status },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      {transition.label}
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

                  <Can anyOf={def.permission}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{def.formTitle}</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {def.fields.map((field) =>
                            field.kind === 'select' ? (
                              <Select
                                key={field.name}
                                label={field.label}
                                value={form[field.name] ?? ''}
                                onChange={(e) => updateForm(def.key, field.name, e.target.value)}
                              >
                                {field.options.map((option) => (
                                  <option key={option} value={option}>
                                    {option}
                                  </option>
                                ))}
                              </Select>
                            ) : (
                              <Input
                                key={field.name}
                                label={field.label}
                                type={field.kind === 'number' ? 'number' : field.kind === 'date' ? 'date' : 'text'}
                                value={form[field.name] ?? ''}
                                onChange={(e) => updateForm(def.key, field.name, e.target.value)}
                              />
                            ),
                          )}
                        </div>
                        <div>
                          <Button disabled={busy === def.key || blocked} onClick={() => void createRow(def)}>
                            {def.createLabel}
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
