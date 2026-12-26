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

interface FieldDef {
  name: string;
  label: string;
  kind?: 'text' | 'date' | 'number' | 'select' | 'textarea';
  options?: string[];
  required?: boolean;
  initial?: string;
}

interface ActionDef {
  label: string;
  next: string;
}

interface ResourceDef {
  key: string;
  tab: string;
  endpoint: string;
  writePermission: string;
  columns: { header: string; render: (row: Row) => string }[];
  fields: FieldDef[];
  createLabel: string;
  notice: string;
  actions: (status: string) => ActionDef[];
}

const WRITE = 'complianceplus:write:compliance';
const MANAGE = 'complianceplus:manage:regulatory';

const text =
  (key: string) =>
  (row: Row): string =>
    row[key] === null || row[key] === undefined || row[key] === '' ? '-' : String(row[key]);

const patient =
  (key: string) =>
  (row: Row): string =>
    typeof row[key] === 'string' && row[key] ? (row[key] as string).slice(0, 8) : '-';

const yesNo =
  (key: string) =>
  (row: Row): string =>
    row[key] ? 'Yes' : 'No';

const RESOURCES: ResourceDef[] = [
  {
    key: 'nabh',
    tab: 'NABH evidence',
    endpoint: '/compliance-plus/nabh-evidence',
    writePermission: WRITE,
    columns: [
      { header: 'Standard', render: text('standardCode') },
      { header: 'Chapter', render: text('chapter') },
      { header: 'Period', render: text('period') },
      { header: 'Evidence ref', render: text('evidenceRef') },
    ],
    fields: [
      { name: 'standardCode', label: 'Standard code', required: true },
      { name: 'chapter', label: 'Chapter' },
      { name: 'period', label: 'Period', required: true },
      { name: 'evidenceRef', label: 'Evidence ref' },
    ],
    createLabel: 'Create NABH evidence',
    notice: 'NABH evidence saved.',
    actions: (status) => {
      if (status === 'DRAFT') return [{ label: 'Submit', next: 'SUBMITTED' }];
      if (status === 'SUBMITTED') return [{ label: 'Accept', next: 'ACCEPTED' }];
      return [];
    },
  },
  {
    key: 'calendar',
    tab: 'Calendar',
    endpoint: '/compliance-plus/calendar',
    writePermission: WRITE,
    columns: [
      { header: 'Code', render: text('complianceCode') },
      { header: 'Title', render: text('title') },
      { header: 'Due date', render: text('dueDate') },
      { header: 'Owner', render: text('owner') },
    ],
    fields: [
      { name: 'complianceCode', label: 'Compliance code', required: true },
      { name: 'title', label: 'Title', required: true },
      { name: 'dueDate', label: 'Due date', kind: 'date', required: true },
      { name: 'owner', label: 'Owner' },
    ],
    createLabel: 'Create calendar item',
    notice: 'Calendar item saved.',
    actions: (status) => {
      if (status === 'PENDING') {
        return [
          { label: 'Complete', next: 'COMPLETED' },
          { label: 'Mark overdue', next: 'OVERDUE' },
        ];
      }
      if (status === 'OVERDUE') return [{ label: 'Complete', next: 'COMPLETED' }];
      return [];
    },
  },
  {
    key: 'mm',
    tab: 'M&M',
    endpoint: '/compliance-plus/mm-cases',
    writePermission: WRITE,
    columns: [
      { header: 'Case date', render: text('caseDate') },
      { header: 'Patient', render: patient('patientId') },
      { header: 'Diagnosis', render: text('diagnosis') },
    ],
    fields: [
      { name: 'caseDate', label: 'Case date', kind: 'date', required: true },
      { name: 'patientId', label: 'Patient ID' },
      { name: 'diagnosis', label: 'Diagnosis' },
      { name: 'discussionSummary', label: 'Discussion summary' },
      { name: 'actionItems', label: 'Action items' },
    ],
    createLabel: 'Create M&M case',
    notice: 'M&M case saved.',
    actions: (status) => {
      if (status === 'OPEN') {
        return [
          { label: 'Mark reviewed', next: 'REVIEWED' },
          { label: 'Close', next: 'CLOSED' },
        ];
      }
      if (status === 'REVIEWED') return [{ label: 'Close', next: 'CLOSED' }];
      return [];
    },
  },
  {
    key: 'registry',
    tab: 'Outcome registry',
    endpoint: '/compliance-plus/outcome-registry',
    writePermission: WRITE,
    columns: [
      { header: 'Registry', render: text('registryCode') },
      { header: 'Patient', render: patient('patientId') },
      { header: 'Procedure/condition', render: text('procedureOrCondition') },
      { header: 'Outcome', render: text('outcome') },
      { header: 'Recorded at', render: text('recordedAt') },
    ],
    fields: [
      { name: 'registryCode', label: 'Registry code', required: true },
      { name: 'patientId', label: 'Patient ID' },
      { name: 'procedureOrCondition', label: 'Procedure or condition', required: true },
      { name: 'outcome', label: 'Outcome' },
    ],
    createLabel: 'Enroll in registry',
    notice: 'Registry entry saved.',
    actions: () => [],
  },
  {
    key: 'pv',
    tab: 'PV & device vigilance',
    endpoint: '/compliance-plus/pv-events',
    writePermission: WRITE,
    columns: [
      { header: 'Drug/device', render: text('drugOrDevice') },
      { header: 'Event type', render: text('eventType') },
      { header: 'Severity', render: text('severity') },
      { header: 'Reported to authority', render: yesNo('reportedToAuthority') },
    ],
    fields: [
      { name: 'drugOrDevice', label: 'Drug or device', required: true },
      { name: 'eventType', label: 'Event type', kind: 'select', options: ['ADR', 'DEVICE_VIGILANCE'], initial: 'ADR' },
      { name: 'severity', label: 'Severity', required: true },
      { name: 'patientId', label: 'Patient ID' },
      { name: 'description', label: 'Description' },
    ],
    createLabel: 'Report PV event',
    notice: 'PV event reported.',
    actions: (status) => {
      if (status === 'REPORTED') {
        return [
          { label: 'Review', next: 'UNDER_REVIEW' },
          { label: 'Submit', next: 'SUBMITTED' },
        ];
      }
      if (status === 'UNDER_REVIEW') return [{ label: 'Submit', next: 'SUBMITTED' }];
      if (status === 'SUBMITTED') return [{ label: 'Close', next: 'CLOSED' }];
      return [];
    },
  },
  {
    key: 'rules',
    tab: 'Rule versions',
    endpoint: '/compliance-plus/rule-versions',
    writePermission: MANAGE,
    columns: [
      { header: 'Rule code', render: text('ruleCode') },
      { header: 'Title', render: text('title') },
      { header: 'Effective from', render: text('effectiveFrom') },
      { header: 'Effective to', render: text('effectiveTo') },
    ],
    fields: [
      { name: 'ruleCode', label: 'Rule code', required: true },
      { name: 'title', label: 'Title', required: true },
      { name: 'effectiveFrom', label: 'Effective from', kind: 'date', required: true },
      { name: 'effectiveTo', label: 'Effective to', kind: 'date' },
    ],
    createLabel: 'Create rule version',
    notice: 'Rule version saved.',
    actions: (status) => (status === 'ACTIVE' ? [{ label: 'Supersede', next: 'SUPERSEDED' }] : []),
  },
  {
    key: 'alerts',
    tab: 'Alerts',
    endpoint: '/compliance-plus/alerts',
    writePermission: MANAGE,
    columns: [
      { header: 'Rule code', render: text('ruleCode') },
      { header: 'Title', render: text('title') },
      { header: 'Impact assessment', render: text('impactAssessment') },
      { header: 'Acknowledged at', render: text('acknowledgedAt') },
    ],
    fields: [
      { name: 'ruleCode', label: 'Rule code' },
      { name: 'title', label: 'Title', required: true },
      { name: 'impactAssessment', label: 'Impact assessment' },
    ],
    createLabel: 'Create alert',
    notice: 'Alert saved.',
    actions: (status) => {
      if (status === 'OPEN') {
        return [
          { label: 'Acknowledge', next: 'ACKNOWLEDGED' },
          { label: 'Close', next: 'CLOSED' },
        ];
      }
      if (status === 'ACKNOWLEDGED') return [{ label: 'Close', next: 'CLOSED' }];
      return [];
    },
  },
  {
    key: 'submissions',
    tab: 'Statutory submissions',
    endpoint: '/compliance-plus/statutory-submissions',
    writePermission: MANAGE,
    columns: [
      { header: 'Type', render: text('submissionType') },
      { header: 'Period', render: text('period') },
      { header: 'Reference no', render: text('referenceNo') },
      { header: 'Submitted at', render: text('submittedAt') },
    ],
    fields: [
      {
        name: 'submissionType',
        label: 'Submission type',
        kind: 'select',
        options: ['PCPNDT', 'BMW', 'NDPS', 'AERB', 'IDSP', 'BIRTH_DEATH', 'NABH', 'GST'],
        initial: 'PCPNDT',
      },
      { name: 'period', label: 'Period', required: true },
      { name: 'referenceNo', label: 'Reference no' },
    ],
    createLabel: 'Create statutory submission',
    notice: 'Statutory submission saved.',
    actions: (status) => {
      if (status === 'PENDING') {
        return [
          { label: 'Submit', next: 'SUBMITTED' },
          { label: 'Reject', next: 'REJECTED' },
        ];
      }
      if (status === 'SUBMITTED') {
        return [
          { label: 'Accept', next: 'ACCEPTED' },
          { label: 'Reject', next: 'REJECTED' },
        ];
      }
      return [];
    },
  },
  {
    key: 'pcpndt',
    tab: 'PCPNDT',
    endpoint: '/compliance-plus/pcpndt-forms',
    writePermission: WRITE,
    columns: [
      { header: 'Form type', render: text('formType') },
      { header: 'Patient', render: patient('patientId') },
      { header: 'Registration no', render: text('registrationNo') },
      { header: 'Submitted at', render: text('submittedAt') },
    ],
    fields: [
      { name: 'formType', label: 'Form type', kind: 'select', options: ['F', 'III'], initial: 'F' },
      { name: 'patientId', label: 'Patient ID' },
      { name: 'registrationNo', label: 'Registration no' },
    ],
    createLabel: 'Create PCPNDT form',
    notice: 'PCPNDT form saved.',
    actions: (status) => {
      if (status === 'DRAFT') return [{ label: 'Submit', next: 'SUBMITTED' }];
      if (status === 'SUBMITTED') return [{ label: 'Accept', next: 'ACCEPTED' }];
      return [];
    },
  },
  {
    key: 'mtp',
    tab: 'MTP',
    endpoint: '/compliance-plus/mtp-records',
    writePermission: WRITE,
    columns: [
      { header: 'Patient', render: patient('patientId') },
      { header: 'Gestation weeks', render: text('gestationWeeks') },
      { header: 'Approval ref', render: text('approvalRef') },
      { header: 'Approved at', render: text('approvedAt') },
    ],
    fields: [
      { name: 'patientId', label: 'Patient ID' },
      { name: 'gestationWeeks', label: 'Gestation weeks', kind: 'number' },
      { name: 'approvalRef', label: 'Approval ref' },
    ],
    createLabel: 'Create MTP record',
    notice: 'MTP record saved.',
    actions: (status) => {
      if (status === 'PENDING') {
        return [
          { label: 'Approve', next: 'APPROVED' },
          { label: 'Reject', next: 'REJECTED' },
        ];
      }
      if (status === 'APPROVED') return [{ label: 'Complete', next: 'COMPLETED' }];
      return [];
    },
  },
  {
    key: 'birthDeath',
    tab: 'Birth-death',
    endpoint: '/compliance-plus/birth-death-reports',
    writePermission: WRITE,
    columns: [
      { header: 'Type', render: text('reportType') },
      { header: 'Patient', render: patient('patientId') },
      { header: 'Municipal ref', render: text('municipalRef') },
      { header: 'Reported at', render: text('reportedAt') },
    ],
    fields: [
      { name: 'reportType', label: 'Report type', kind: 'select', options: ['BIRTH', 'DEATH'], initial: 'BIRTH' },
      { name: 'patientId', label: 'Patient ID' },
      { name: 'municipalRef', label: 'Municipal ref' },
    ],
    createLabel: 'Create birth/death report',
    notice: 'Birth/death report saved.',
    actions: (status) => {
      if (status === 'PENDING') return [{ label: 'Mark reported', next: 'REPORTED' }];
      if (status === 'REPORTED') return [{ label: 'Mark registered', next: 'REGISTERED' }];
      return [];
    },
  },
  {
    key: 'inspection',
    tab: 'Inspection evidence',
    endpoint: '/compliance-plus/inspection-evidence',
    writePermission: WRITE,
    columns: [
      { header: 'Licence type', render: text('licenceType') },
      { header: 'Evidence ref', render: text('evidenceRef') },
      { header: 'Valid until', render: text('validUntil') },
    ],
    fields: [
      { name: 'licenceType', label: 'Licence type', required: true },
      { name: 'evidenceRef', label: 'Evidence ref' },
      { name: 'validUntil', label: 'Valid until', kind: 'date' },
    ],
    createLabel: 'Create inspection evidence',
    notice: 'Inspection evidence saved.',
    actions: (status) => {
      if (status === 'VALID') {
        return [
          { label: 'Mark expiring', next: 'EXPIRING' },
          { label: 'Mark expired', next: 'EXPIRED' },
        ];
      }
      if (status === 'EXPIRING') return [{ label: 'Mark expired', next: 'EXPIRED' }];
      return [];
    },
  },
];

const SUMMARY_CARDS: [string, string][] = [
  ['pendingNabhEvidence', 'Pending NABH evidence'],
  ['openCalendarItems', 'Open calendar items'],
  ['openMmCases', 'Open M&M cases'],
  ['activeRegistryEntries', 'Active registry entries'],
  ['openPvEvents', 'Open PV events'],
  ['activeRuleVersions', 'Active rule versions'],
  ['openAlerts', 'Open alerts'],
  ['pendingSubmissions', 'Pending submissions'],
  ['pendingPcpndtForms', 'Pending PCPNDT forms'],
  ['pendingMtpRecords', 'Pending MTP records'],
  ['pendingBirthDeathReports', 'Pending birth-death reports'],
  ['expiringLicences', 'Expiring licences'],
];

const initialForms = Object.fromEntries(
  RESOURCES.map((r) => [
    r.key,
    Object.fromEntries(r.fields.map((f) => [f.name, f.initial ?? ''])),
  ]),
);

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACCEPTED', 'COMPLETED', 'CLOSED', 'APPROVED', 'REGISTERED', 'ACTIVE', 'VALID', 'ENROLLED'].includes(upper)) {
    return 'success';
  }
  if (['REJECTED', 'EXPIRED', 'OVERDUE'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING', 'OPEN', 'REPORTED', 'EXPIRING'].includes(upper)) return 'warning';
  if (['SUBMITTED', 'UNDER_REVIEW', 'REVIEWED', 'FOLLOW_UP', 'SUPERSEDED', 'ACKNOWLEDGED'].includes(upper)) {
    return 'information';
  }
  return 'neutral';
}

export function CompliancePlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('nabh');
  const [data, setData] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Record<string, number> | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(initialForms);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const lists = await Promise.all(
        RESOURCES.map((r) => apiFetch<Row[]>(r.endpoint).catch(() => [] as Row[])),
      );
      const sum = await apiFetch<Record<string, number>>('/compliance-plus/summary').catch(() => null);
      const next: Record<string, Row[]> = {};
      RESOURCES.forEach((r, index) => {
        const rows = lists[index];
        next[r.key] = Array.isArray(rows) ? rows : [];
      });
      setData(next);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load compliance workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['complianceplus'], load);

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

  async function create(resource: ResourceDef) {
    const form = forms[resource.key] ?? {};
    const payload: Record<string, unknown> = {};
    for (const field of resource.fields) {
      const raw = (form[field.name] ?? field.initial ?? '').trim();
      if (raw === '') payload[field.name] = null;
      else if (field.kind === 'number') payload[field.name] = Number(raw);
      else payload[field.name] = raw;
    }
    const ok = await act(resource.endpoint, resource.key, payload);
    if (ok) {
      setForms((prev) => ({ ...prev, [resource.key]: initialForms[resource.key] }));
      setNotice(resource.notice);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Compliance, NABH & Regulatory Vigilance')}
        description="NABH evidence, compliance calendar, M&M, outcome registry, PV vigilance, regulatory rules, alerts, statutory filings, PCPNDT, MTP, birth-death and inspection evidence."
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
            {SUMMARY_CARDS.map(([key, label]) => (
              <ContentPanel key={key}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{String(summary[key] ?? 0)}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            {RESOURCES.map((resource) => (
              <TabsTrigger key={resource.key} value={resource.key}>
                {resource.tab}
              </TabsTrigger>
            ))}
          </TabsList>

          {RESOURCES.map((resource) => {
            const rows = data[resource.key] ?? [];
            const form = forms[resource.key] ?? {};
            const canCreate = resource.fields
              .filter((f) => f.required)
              .every((f) => (form[f.name] ?? f.initial ?? '').trim() !== '');
            return (
              <TabsContent key={resource.key} value={resource.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {resource.columns.map((column) => (
                            <TableHead key={column.header}>{column.header}</TableHead>
                          ))}
                          <TableHead>Status</TableHead>
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {rows.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={resource.columns.length + 2}>No records recorded.</TableCell>
                          </TableRow>
                        ) : null}
                        {rows.map((row) => {
                          const status = String(row.status ?? '');
                          return (
                            <TableRow key={String(row.id)}>
                              {resource.columns.map((column) => (
                                <TableCell key={column.header}>{column.render(row)}</TableCell>
                              ))}
                              <TableCell>
                                <Badge variant={statusTone(status)}>{status}</Badge>
                              </TableCell>
                              <TableCell>
                                <Can anyOf={resource.writePermission}>
                                  <div style={{ display: 'flex', gap: 6 }}>
                                    {resource.actions(status).map((action) => (
                                      <Button
                                        key={action.label}
                                        size="sm"
                                        variant="outline"
                                        disabled={busy === `${resource.key}-${row.id}`}
                                        onClick={() =>
                                          void act(
                                            `${resource.endpoint}/${row.id}/status`,
                                            `${resource.key}-${row.id}`,
                                            { status: action.next },
                                            'PATCH',
                                          )
                                        }
                                      >
                                        {action.label}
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

                  <Can anyOf={resource.writePermission}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{resource.tab}</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {resource.fields.map((field) => {
                            const value = form[field.name] ?? field.initial ?? '';
                            const update = (next: string) =>
                              setForms((prev) => ({
                                ...prev,
                                [resource.key]: { ...prev[resource.key], [field.name]: next },
                              }));
                            if (field.kind === 'select') {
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
                            if (field.kind === 'textarea') {
                              return (
                                <Textarea
                                  key={field.name}
                                  aria-label={field.label}
                                  rows={2}
                                  value={value}
                                  onChange={(e) => update(e.target.value)}
                                />
                              );
                            }
                            return (
                              <Input
                                key={field.name}
                                label={field.label}
                                type={field.kind === 'date' ? 'date' : field.kind === 'number' ? 'number' : 'text'}
                                value={value}
                                onChange={(e) => update(e.target.value)}
                              />
                            );
                          })}
                        </div>
                        <div>
                          <Button disabled={busy === resource.key || !canCreate} onClick={() => void create(resource)}>
                            {resource.createLabel}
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
