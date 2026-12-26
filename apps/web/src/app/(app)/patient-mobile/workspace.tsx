'use client';

import { useCallback, useEffect, useState, type ReactNode } from 'react';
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

interface Field {
  name: string;
  label: string;
  kind?: 'input' | 'select';
  options?: string[];
  defaultValue?: string;
  required?: boolean;
}

interface RowAction {
  label: string;
  status: string;
  from: string[];
  outline?: boolean;
}

interface Column {
  label: string;
  render: (row: Row) => ReactNode;
}

interface Resource {
  key: string;
  label: string;
  endpoint: string;
  writePerm: string;
  createLabel: string;
  fields: Field[];
  columns: Column[];
  actions: RowAction[];
}

interface Summary {
  activeSessions: number;
  activePushTokens: number;
  enrolledBiometrics: number;
  activeDeepLinks: number;
  capturedConsents: number;
  queuedOfflineRecords: number;
  queuedNotifications: number;
  activeLanguagePrefs: number;
}

function text(value: unknown): string {
  return value === null || value === undefined ? '' : String(value);
}

function patientCell(row: Row): string {
  const value = text(row.patientId);
  return value ? value.slice(0, 8) : '-';
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'ENROLLED', 'VERIFIED', 'SYNCED', 'SENT', 'CAPTURED'].includes(upper)) return 'success';
  if (['REVOKED', 'INACTIVE', 'FAILED'].includes(upper)) return 'critical';
  if (['QUEUED'].includes(upper)) return 'warning';
  return 'neutral';
}

function statusColumn(): Column {
  return {
    label: 'Status',
    render: (row) => <Badge variant={statusTone(text(row.status))}>{text(row.status)}</Badge>,
  };
}

function column(label: string, key: string, format?: (row: Row) => string): Column {
  return { label, render: (row) => (format ? format(row) : text(row[key]) || '-') };
}

const RESOURCES: Resource[] = [
  {
    key: 'sessions',
    label: 'Sessions',
    endpoint: '/patient-mobile/sessions',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Create session',
    fields: [
      { name: 'patientId', label: 'Session patient ID' },
      { name: 'deviceId', label: 'Session device ID' },
      { name: 'platform', label: 'Session platform', kind: 'select', options: ['ANDROID', 'IOS', 'WEB'], defaultValue: 'ANDROID', required: true },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Device', 'deviceId'),
      column('Platform', 'platform'),
      statusColumn(),
      column('Started at', 'startedAt'),
      column('Ended at', 'endedAt'),
    ],
    actions: [
      { label: 'End', status: 'ENDED', from: ['ACTIVE'] },
      { label: 'Reactivate', status: 'ACTIVE', from: ['ENDED'], outline: true },
    ],
  },
  {
    key: 'push-tokens',
    label: 'Push tokens',
    endpoint: '/patient-mobile/push-tokens',
    writePerm: 'patientmobile:manage:push',
    createLabel: 'Register push token',
    fields: [
      { name: 'patientId', label: 'Push patient ID' },
      { name: 'platform', label: 'Push platform', kind: 'select', options: ['ANDROID', 'IOS', 'WEB'], defaultValue: 'ANDROID', required: true },
      { name: 'tokenRef', label: 'Push token reference' },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Platform', 'platform'),
      column('Token ref', 'tokenRef'),
      statusColumn(),
    ],
    actions: [
      { label: 'Revoke', status: 'REVOKED', from: ['ACTIVE'] },
      { label: 'Activate', status: 'ACTIVE', from: ['REVOKED'], outline: true },
    ],
  },
  {
    key: 'biometric',
    label: 'Biometric',
    endpoint: '/patient-mobile/biometric',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Enroll biometric',
    fields: [
      { name: 'patientId', label: 'Biometric patient ID' },
      { name: 'method', label: 'Biometric method', kind: 'select', options: ['FINGERPRINT', 'FACE'], defaultValue: 'FINGERPRINT', required: true },
      { name: 'deviceId', label: 'Biometric device ID' },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Method', 'method'),
      column('Device', 'deviceId'),
      statusColumn(),
      column('Enrolled at', 'enrolledAt'),
    ],
    actions: [
      { label: 'Revoke', status: 'REVOKED', from: ['ENROLLED'] },
      { label: 'Re-enroll', status: 'ENROLLED', from: ['REVOKED'], outline: true },
    ],
  },
  {
    key: 'deep-links',
    label: 'Deep links',
    endpoint: '/patient-mobile/deep-links',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Create deep link',
    fields: [
      { name: 'linkCode', label: 'Deep link code', required: true },
      { name: 'targetPath', label: 'Target path', required: true },
    ],
    columns: [column('Link code', 'linkCode'), column('Target path', 'targetPath'), statusColumn()],
    actions: [
      { label: 'Deactivate', status: 'INACTIVE', from: ['ACTIVE'] },
      { label: 'Activate', status: 'ACTIVE', from: ['INACTIVE'], outline: true },
    ],
  },
  {
    key: 'consent-capture',
    label: 'Consent capture',
    endpoint: '/patient-mobile/consent-capture',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Capture consent',
    fields: [
      { name: 'patientId', label: 'Consent patient ID' },
      { name: 'consentType', label: 'Consent type', required: true },
      { name: 'languageCode', label: 'Consent language', defaultValue: 'en', required: true },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Consent type', 'consentType'),
      column('Language', 'languageCode'),
      statusColumn(),
      column('Captured at', 'capturedAt'),
    ],
    actions: [{ label: 'Verify', status: 'VERIFIED', from: ['CAPTURED'] }],
  },
  {
    key: 'offline-records',
    label: 'Offline records',
    endpoint: '/patient-mobile/offline-records',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Queue offline record',
    fields: [
      { name: 'patientId', label: 'Offline patient ID' },
      { name: 'recordType', label: 'Offline record type', required: true },
      { name: 'payload', label: 'Offline payload' },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Record type', 'recordType'),
      column('Payload', 'payload'),
      statusColumn(),
      column('Synced at', 'syncedAt'),
    ],
    actions: [
      { label: 'Mark synced', status: 'SYNCED', from: ['QUEUED', 'FAILED'] },
      { label: 'Mark failed', status: 'FAILED', from: ['QUEUED'], outline: true },
      { label: 'Requeue', status: 'QUEUED', from: ['FAILED'], outline: true },
    ],
  },
  {
    key: 'notifications',
    label: 'Notifications',
    endpoint: '/patient-mobile/notifications',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Queue notification',
    fields: [
      { name: 'patientId', label: 'Notification patient ID' },
      { name: 'title', label: 'Notification title', required: true },
      { name: 'body', label: 'Notification body' },
    ],
    columns: [
      column('Patient', 'patientId', patientCell),
      column('Title', 'title'),
      column('Body', 'body'),
      statusColumn(),
      column('Sent at', 'sentAt'),
    ],
    actions: [
      { label: 'Mark sent', status: 'SENT', from: ['QUEUED', 'FAILED'] },
      { label: 'Mark failed', status: 'FAILED', from: ['QUEUED'], outline: true },
      { label: 'Requeue', status: 'QUEUED', from: ['FAILED'], outline: true },
    ],
  },
  {
    key: 'language-prefs',
    label: 'Language prefs',
    endpoint: '/patient-mobile/language-prefs',
    writePerm: 'patientmobile:write:app',
    createLabel: 'Save language pref',
    fields: [
      { name: 'patientId', label: 'Language patient ID' },
      { name: 'localeCode', label: 'Locale code', defaultValue: 'en', required: true },
    ],
    columns: [column('Patient', 'patientId', patientCell), column('Locale', 'localeCode'), statusColumn()],
    actions: [
      { label: 'Deactivate', status: 'INACTIVE', from: ['ACTIVE'] },
      { label: 'Activate', status: 'ACTIVE', from: ['INACTIVE'], outline: true },
    ],
  },
];

const SUMMARY_CARDS: { key: keyof Summary; label: string }[] = [
  { key: 'activeSessions', label: 'Active sessions' },
  { key: 'activePushTokens', label: 'Active push tokens' },
  { key: 'enrolledBiometrics', label: 'Enrolled biometrics' },
  { key: 'activeDeepLinks', label: 'Active deep links' },
  { key: 'capturedConsents', label: 'Captured consents' },
  { key: 'queuedOfflineRecords', label: 'Queued offline records' },
  { key: 'queuedNotifications', label: 'Queued notifications' },
  { key: 'activeLanguagePrefs', label: 'Active language prefs' },
];

function defaultForm(resource: Resource): Record<string, string> {
  return Object.fromEntries(resource.fields.map((field) => [field.name, field.defaultValue ?? '']));
}

export function PatientMobileWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('sessions');
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Summary | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(() =>
    Object.fromEntries(RESOURCES.map((resource) => [resource.key, defaultForm(resource)])),
  );
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [lists, sum] = await Promise.all([
        Promise.all(RESOURCES.map((resource) => apiFetch<Row[]>(resource.endpoint).catch(() => [] as Row[]))),
        apiFetch<Summary>('/patient-mobile/summary').catch(() => null),
      ]);
      setRows(Object.fromEntries(RESOURCES.map((resource, index) => [resource.key, Array.isArray(lists[index]) ? lists[index] : []])));
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient mobile workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patientmobile'], load);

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

  function updateField(resource: Resource, name: string, value: string) {
    setForms((prev) => ({ ...prev, [resource.key]: { ...(prev[resource.key] ?? defaultForm(resource)), [name]: value } }));
  }

  async function createRecord(resource: Resource) {
    const form = forms[resource.key] ?? defaultForm(resource);
    const payload = Object.fromEntries(resource.fields.map((field) => [field.name, form[field.name]?.trim() || null]));
    const ok = await act(resource.endpoint, resource.key, payload);
    if (ok) {
      setForms((prev) => ({ ...prev, [resource.key]: defaultForm(resource) }));
      setNotice(`${resource.label} record created.`);
    }
  }

  function canCreate(resource: Resource): boolean {
    const form = forms[resource.key] ?? defaultForm(resource);
    return resource.fields.every((field) => !field.required || (form[field.name] ?? '').trim().length > 0);
  }

  const cards = summary ? SUMMARY_CARDS.map((card) => ({ label: card.label, value: String(summary[card.key] ?? 0) })) : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient Mobile App Backend')}
        description="Patient mobile backend: app sessions, push tokens, biometric login, deep links, consent capture, offline sync, notifications and language preferences."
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
            {RESOURCES.map((resource) => (
              <TabsTrigger key={resource.key} value={resource.key}>
                {resource.label}
              </TabsTrigger>
            ))}
          </TabsList>

          {RESOURCES.map((resource) => {
            const list = rows[resource.key] ?? [];
            const form = forms[resource.key] ?? defaultForm(resource);
            return (
              <TabsContent key={resource.key} value={resource.key}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {resource.columns.map((col) => (
                            <TableHead key={col.label}>{col.label}</TableHead>
                          ))}
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {list.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={resource.columns.length + 1}>No {resource.label.toLowerCase()} recorded.</TableCell>
                          </TableRow>
                        ) : null}
                        {list.map((row, index) => {
                          const id = text(row.id) || String(index);
                          const status = text(row.status);
                          return (
                            <TableRow key={id}>
                              {resource.columns.map((col) => (
                                <TableCell key={col.label}>{col.render(row)}</TableCell>
                              ))}
                              <TableCell>
                                <Can anyOf={resource.writePerm}>
                                  <div style={{ display: 'flex', gap: 6 }}>
                                    {resource.actions
                                      .filter((action) => action.from.includes(status))
                                      .map((action) => (
                                        <Button
                                          key={action.label}
                                          size="sm"
                                          variant={action.outline ? 'outline' : undefined}
                                          disabled={busy === `${resource.key}-${id}`}
                                          onClick={() =>
                                            void act(`${resource.endpoint}/${id}/status`, `${resource.key}-${id}`, { status: action.status }, 'PATCH')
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

                  <Can anyOf={resource.writePerm}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{resource.createLabel}</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {resource.fields.map((field) =>
                            field.kind === 'select' ? (
                              <Select
                                key={field.name}
                                label={field.label}
                                value={form[field.name] ?? ''}
                                onChange={(e) => updateField(resource, field.name, e.target.value)}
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
                                value={form[field.name] ?? ''}
                                onChange={(e) => updateField(resource, field.name, e.target.value)}
                              />
                            ),
                          )}
                        </div>
                        <div>
                          <Button disabled={busy === resource.key || !canCreate(resource)} onClick={() => void createRecord(resource)}>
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
