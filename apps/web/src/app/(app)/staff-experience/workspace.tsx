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
  type?: 'text' | 'number' | 'textarea' | 'select';
  options?: string[];
  initial?: string;
}

interface TabDef {
  key: string;
  label: string;
  endpoint: string;
  title: string;
  createLabel: string;
  permission: string;
  statuses: string[];
  columns: { label: string; key: string }[];
  fields: FieldDef[];
}

const TABS: TabDef[] = [
  {
    key: 'role-cockpits',
    label: 'Role cockpits',
    endpoint: '/staff-experience/role-cockpits',
    title: 'Role cockpits',
    createLabel: 'Create role cockpit',
    permission: 'staffexp:write:staff',
    statuses: ['ACTIVE', 'INACTIVE'],
    columns: [
      { label: 'Role', key: 'roleCode' },
      { label: 'Name', key: 'name' },
      { label: 'Landing path', key: 'landingPath' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'roleCode', label: 'Role code' },
      { name: 'name', label: 'Cockpit name' },
      { name: 'landingPath', label: 'Landing path' },
      { name: 'widgets', label: 'Widgets', type: 'textarea' },
    ],
  },
  {
    key: 'courses',
    label: 'Courses',
    endpoint: '/staff-experience/courses',
    title: 'Training courses',
    createLabel: 'Create course',
    permission: 'staffexp:write:staff',
    statuses: ['DRAFT', 'ACTIVE', 'RETIRED'],
    columns: [
      { label: 'Code', key: 'courseCode' },
      { label: 'Title', key: 'title' },
      { label: 'Role', key: 'roleCode' },
      { label: 'Minutes', key: 'durationMinutes' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'courseCode', label: 'Course code' },
      { name: 'title', label: 'Course title' },
      { name: 'roleCode', label: 'Role code' },
      { name: 'durationMinutes', label: 'Duration minutes', type: 'number' },
    ],
  },
  {
    key: 'assignments',
    label: 'Assignments',
    endpoint: '/staff-experience/assignments',
    title: 'Training assignments',
    createLabel: 'Create assignment',
    permission: 'staffexp:write:staff',
    statuses: ['ASSIGNED', 'COMPLETED', 'FAILED'],
    columns: [
      { label: 'Staff', key: 'staffName' },
      { label: 'Status', key: 'status' },
      { label: 'Score %', key: 'scorePct' },
      { label: 'Completed at', key: 'completedAt' },
    ],
    fields: [
      { name: 'staffName', label: 'Staff name' },
      { name: 'courseId', label: 'Course ID' },
      { name: 'scorePct', label: 'Score %', type: 'number' },
    ],
  },
  {
    key: 'super-users',
    label: 'Super users',
    endpoint: '/staff-experience/super-users',
    title: 'Super-user certifications',
    createLabel: 'Create super user',
    permission: 'staffexp:manage:support',
    statuses: ['PENDING', 'CERTIFIED', 'EXPIRED'],
    columns: [
      { label: 'Staff', key: 'staffName' },
      { label: 'Role', key: 'roleCode' },
      { label: 'Status', key: 'status' },
      { label: 'Certified at', key: 'certifiedAt' },
    ],
    fields: [
      { name: 'staffName', label: 'Staff name' },
      { name: 'roleCode', label: 'Role code' },
    ],
  },
  {
    key: 'support-tickets',
    label: 'Support tickets',
    endpoint: '/staff-experience/support-tickets',
    title: 'Support tickets',
    createLabel: 'Create ticket',
    permission: 'staffexp:manage:support',
    statuses: ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'BREACHED'],
    columns: [
      { label: 'Ticket no', key: 'ticketNo' },
      { label: 'Subject', key: 'subject' },
      { label: 'Priority', key: 'priority' },
      { label: 'SLA hours', key: 'slaHours' },
      { label: 'Due at', key: 'dueAt' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'ticketNo', label: 'Ticket number' },
      { name: 'subject', label: 'Subject' },
      { name: 'priority', label: 'Priority', type: 'select', options: ['LOW', 'MEDIUM', 'HIGH'], initial: 'MEDIUM' },
      { name: 'slaHours', label: 'SLA hours', type: 'number' },
    ],
  },
  {
    key: 'saved-views',
    label: 'Saved views',
    endpoint: '/staff-experience/saved-views',
    title: 'Saved views',
    createLabel: 'Create saved view',
    permission: 'staffexp:write:staff',
    statuses: ['ACTIVE', 'INACTIVE'],
    columns: [
      { label: 'Module', key: 'moduleCode' },
      { label: 'Name', key: 'name' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'moduleCode', label: 'Module code' },
      { name: 'name', label: 'View name' },
      { name: 'filterJson', label: 'Filter JSON', type: 'textarea' },
    ],
  },
  {
    key: 'help-articles',
    label: 'Help',
    endpoint: '/staff-experience/help-articles',
    title: 'Help articles',
    createLabel: 'Create help article',
    permission: 'staffexp:write:staff',
    statuses: ['PUBLISHED', 'DRAFT'],
    columns: [
      { label: 'Slug', key: 'slug' },
      { label: 'Title', key: 'title' },
      { label: 'Language', key: 'languageCode' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'slug', label: 'Slug' },
      { name: 'title', label: 'Title' },
      { name: 'languageCode', label: 'Language code', initial: 'en' },
      { name: 'body', label: 'Body', type: 'textarea' },
    ],
  },
  {
    key: 'guided-tours',
    label: 'Guided tours',
    endpoint: '/staff-experience/guided-tours',
    title: 'Guided tours',
    createLabel: 'Create guided tour',
    permission: 'staffexp:write:staff',
    statuses: ['ACTIVE', 'INACTIVE'],
    columns: [
      { label: 'Tour code', key: 'tourCode' },
      { label: 'Role', key: 'roleCode' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'tourCode', label: 'Tour code' },
      { name: 'roleCode', label: 'Role code' },
      { name: 'stepsJson', label: 'Steps JSON', type: 'textarea' },
    ],
  },
  {
    key: 'notification-prefs',
    label: 'Notification prefs',
    endpoint: '/staff-experience/notification-prefs',
    title: 'Notification preferences',
    createLabel: 'Create preference',
    permission: 'staffexp:write:staff',
    statuses: ['ACTIVE', 'INACTIVE'],
    columns: [
      { label: 'Channel', key: 'channel' },
      { label: 'Event type', key: 'eventType' },
      { label: 'Enabled', key: 'enabled' },
      { label: 'Status', key: 'status' },
    ],
    fields: [
      { name: 'channel', label: 'Channel', type: 'select', options: ['EMAIL', 'SMS', 'PUSH', 'IN_APP'], initial: 'IN_APP' },
      { name: 'eventType', label: 'Event type' },
    ],
  },
  {
    key: 'release-notes',
    label: 'Release notes',
    endpoint: '/staff-experience/release-notes',
    title: 'Release notes',
    createLabel: 'Create release note',
    permission: 'staffexp:write:staff',
    statuses: ['DRAFT', 'PUBLISHED'],
    columns: [
      { label: 'Version', key: 'version' },
      { label: 'Title', key: 'title' },
      { label: 'Status', key: 'status' },
      { label: 'Published at', key: 'publishedAt' },
    ],
    fields: [
      { name: 'version', label: 'Version' },
      { name: 'title', label: 'Title' },
      { name: 'body', label: 'Body', type: 'textarea' },
    ],
  },
  {
    key: 'shift-handovers',
    label: 'Shift handovers',
    endpoint: '/staff-experience/shift-handovers',
    title: 'Shift handover notes',
    createLabel: 'Create handover',
    permission: 'staffexp:write:staff',
    statuses: ['DRAFT', 'ACCEPTED'],
    columns: [
      { label: 'Ward', key: 'ward' },
      { label: 'Shift', key: 'shift' },
      { label: 'Staff', key: 'staffName' },
      { label: 'Status', key: 'status' },
      { label: 'Accepted at', key: 'acceptedAt' },
    ],
    fields: [
      { name: 'ward', label: 'Ward' },
      { name: 'shift', label: 'Shift' },
      { name: 'staffName', label: 'Staff name' },
      { name: 'notes', label: 'Notes', type: 'textarea' },
    ],
  },
];

interface Summary {
  activeCockpits: number;
  activeCourses: number;
  completedAssignments: number;
  certifiedSuperUsers: number;
  openTickets: number;
  breachedTickets: number;
  activeSavedViews: number;
  publishedHelpArticles: number;
  activeGuidedTours: number;
  activeNotificationPrefs: number;
  publishedReleaseNotes: number;
  pendingShiftHandovers: number;
}

function initialForm(tab: TabDef): Record<string, string> {
  const form: Record<string, string> = {};
  for (const field of tab.fields) form[field.name] = field.initial ?? '';
  return form;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'CERTIFIED', 'RESOLVED', 'PUBLISHED', 'ACCEPTED'].includes(upper)) return 'success';
  if (['FAILED', 'EXPIRED', 'BREACHED', 'INACTIVE', 'RETIRED'].includes(upper)) return 'critical';
  if (['PENDING', 'OPEN', 'ASSIGNED', 'DRAFT'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

function TabPanel({
  tab,
  rows,
  busy,
  onCreate,
  onStatus,
}: {
  tab: TabDef;
  rows: Row[];
  busy: string | null;
  onCreate: (endpoint: string, body: Record<string, unknown>, formReset: () => void) => Promise<boolean>;
  onStatus: (path: string, body: Record<string, unknown>) => Promise<boolean>;
}) {
  const [form, setForm] = useState<Record<string, string>>(() => initialForm(tab));
  const [rowStatus, setRowStatus] = useState<Record<string, string>>({});

  async function submit() {
    const body: Record<string, unknown> = {};
    for (const field of tab.fields) {
      const raw = (form[field.name] ?? '').trim();
      if (!raw) continue;
      body[field.name] = field.type === 'number' ? Number(raw) : raw;
    }
    const ok = await onCreate(tab.endpoint, body, () => setForm(initialForm(tab)));
    if (ok) setForm(initialForm(tab));
  }

  const required = tab.fields.slice(0, 2).filter((field) => field.type !== 'select');

  return (
    <Stack gap={16}>
      <ContentPanel>
        <Table>
          <TableHeader>
            <TableRow>
              {tab.columns.map((column) => (
                <TableHead key={column.key}>{column.label}</TableHead>
              ))}
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell colSpan={tab.columns.length + 1}>No records yet.</TableCell>
              </TableRow>
            ) : null}
            {rows.map((row) => {
              const id = String(row.id ?? '');
              const current = String(row.status ?? '');
              const selected = rowStatus[id] ?? current;
              return (
                <TableRow key={id}>
                  {tab.columns.map((column) => (
                    <TableCell key={column.key}>
                      {column.key === 'status' ? (
                        <Badge variant={statusTone(current)}>{current}</Badge>
                      ) : (
                        String(row[column.key] ?? '-')
                      )}
                    </TableCell>
                  ))}
                  <TableCell>
                    <Can anyOf={tab.permission}>
                      <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <select
                          aria-label={`Status for ${id}`}
                          value={selected}
                          onChange={(e) => setRowStatus({ ...rowStatus, [id]: e.target.value })}
                        >
                          {tab.statuses.map((status) => (
                            <option key={status} value={status}>
                              {status}
                            </option>
                          ))}
                        </select>
                        <Button
                          size="sm"
                          disabled={busy === `${tab.key}-${id}` || selected === current}
                          onClick={() => void onStatus(`${tab.endpoint}/${id}/status`, { status: selected })}
                        >
                          Update status
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </ContentPanel>

      <Can anyOf={tab.permission}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{tab.createLabel}</h2>
          <div style={{ display: 'grid', gap: 10 }}>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
              {tab.fields.map((field) =>
                field.type === 'textarea' ? (
                  <Textarea
                    key={field.name}
                    label={field.label}
                    value={form[field.name] ?? ''}
                    onChange={(e) => setForm({ ...form, [field.name]: e.target.value })}
                  />
                ) : field.type === 'select' ? (
                  <Select
                    key={field.name}
                    label={field.label}
                    value={form[field.name] ?? ''}
                    onChange={(e) => setForm({ ...form, [field.name]: e.target.value })}
                  >
                    {(field.options ?? []).map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                ) : (
                  <Input
                    key={field.name}
                    label={field.label}
                    type={field.type === 'number' ? 'number' : 'text'}
                    value={form[field.name] ?? ''}
                    onChange={(e) => setForm({ ...form, [field.name]: e.target.value })}
                  />
                ),
              )}
            </div>
            <div>
              <Button
                disabled={busy === tab.key || required.some((field) => !(form[field.name] ?? '').trim())}
                onClick={() => void submit()}
              >
                {tab.createLabel}
              </Button>
            </div>
          </div>
        </ContentPanel>
      </Can>
    </Stack>
  );
}

export function StaffExperienceWorkspace({
  apiFetch,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
}) {
  const [tab, setTab] = useState(TABS[0].key);
  const [rowsByTab, setRowsByTab] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const results = await Promise.all([
        ...TABS.map((entry) => apiFetch<Row[]>(entry.endpoint).catch(() => [] as Row[])),
        apiFetch<Summary>('/staff-experience/summary').catch(() => null),
      ]);
      const next: Record<string, Row[]> = {};
      TABS.forEach((entry, index) => {
        const data = results[index];
        next[entry.key] = Array.isArray(data) ? (data as Row[]) : [];
      });
      setRowsByTab(next);
      setSummary(results[TABS.length] as Summary | null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load staff experience workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['staffexp'], load);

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

  async function create(endpoint: string, body: Record<string, unknown>, formReset: () => void) {
    const activeTab = TABS.find((entry) => entry.key === tab) ?? TABS[0];
    const ok = await act(endpoint, activeTab.key, body);
    if (ok) {
      formReset();
      setNotice(`${activeTab.title} saved.`);
    }
    return ok;
  }

  async function updateStatus(path: string, body: Record<string, unknown>) {
    const id = path.split('/').slice(-2)[0];
    const activeTab = TABS.find((entry) => entry.key === tab) ?? TABS[0];
    const ok = await act(path, `${activeTab.key}-${id}`, body, 'PATCH');
    if (ok) setNotice('Status updated.');
    return ok;
  }

  const cards = summary
    ? [
        { label: 'Active cockpits', value: summary.activeCockpits },
        { label: 'Active courses', value: summary.activeCourses },
        { label: 'Completed assignments', value: summary.completedAssignments },
        { label: 'Certified super users', value: summary.certifiedSuperUsers },
        { label: 'Open tickets', value: summary.openTickets },
        { label: 'Breached tickets', value: summary.breachedTickets },
        { label: 'Active saved views', value: summary.activeSavedViews },
        { label: 'Published help articles', value: summary.publishedHelpArticles },
        { label: 'Active guided tours', value: summary.activeGuidedTours },
        { label: 'Active notification prefs', value: summary.activeNotificationPrefs },
        { label: 'Published release notes', value: summary.publishedReleaseNotes },
        { label: 'Pending shift handovers', value: summary.pendingShiftHandovers },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Staff Experience Plus')}
        description="Role cockpits, training, super-user certification, support tickets, saved views, help, guided tours, notification preferences, release notes and shift handovers."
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
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value ?? 0}</div>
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
              <TabPanel
                tab={entry}
                rows={rowsByTab[entry.key] ?? []}
                busy={busy}
                onCreate={create}
                onStatus={updateStatus}
              />
            </TabsContent>
          ))}
        </Tabs>
      </Stack>
    </div>
  );
}
